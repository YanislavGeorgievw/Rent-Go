package bg.rentgo.notifications;

import bg.rentgo.ai.RiskService;
import bg.rentgo.clients.Client;
import bg.rentgo.clients.ClientRepository;
import bg.rentgo.common.ApiException;
import bg.rentgo.notifications.Notification.Type;
import bg.rentgo.rentals.Rental;
import bg.rentgo.rentals.RentalReturned;
import bg.rentgo.rentals.RentalService;
import bg.rentgo.users.CurrentUser;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private static final Logger log = LogManager.getLogger(NotificationService.class);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM. HH:mm");

    private final NotificationRepository notifications;
    private final RentalService rentals;
    private final ClientRepository clients;
    private final RiskService risks;
    private final CurrentUser currentUser;
    private final Clock clock;
    @Value("${rentgo.notifications.expiring-within}")
    private Duration expiringWithin;

    public record NotificationResponse(Long id, Type type, Long rentalId, Long clientId, String message,
                                       Instant createdAt, boolean read) {
    }

    // Връща последните известия на фирмата.
    @Transactional(readOnly = true)
    public List<NotificationResponse> list() {
        return notifications.findTop100ByCompanyIdOrderByCreatedAtDescIdDesc(currentUser.companyId()).stream()
                .map(n -> new NotificationResponse(n.getId(), n.getType(), n.getRentalId(), n.getClientId(),
                        n.getMessage(), n.getCreatedAt(), n.getReadAt() != null)).toList();
    }

    // Отбелязва известие като прочетено, а без номер отбелязва всички.
    public void markRead(Long id) {
        if (notifications.markRead(currentUser.companyId(), id, clock.instant()) == 0 && id != null
                && notifications.findById(id).filter(n -> n.getCompanyId().equals(currentUser.companyId())).isEmpty()) {
            throw ApiException.notFound("Известието не е намерено.");
        }
    }

    // Създава известия за изтичащи и изтекли срокове във всички фирми.
    public void checkDeadlines() {
        Instant now = clock.instant();
        int created = 0;
        for (Rental r : rentals.activeEndingBefore(now.plus(expiringWithin))) {
            boolean expired = r.isOverdue(now);
            String time = TIME.format(r.getPlannedEnd().atZone(clock.getZone()));
            String message = r.getCar().title() + (expired ? " не е върнат в срок от " : " трябва да се върне до ")
                    + r.getClient().getFullName() + ". Срок: " + time;
            Type type = expired ? Type.EXPIRED : Type.EXPIRING;
            created += notifications.addOnce(r.getCompany().getId(), type.name(), r.getId(), r.getClient().getId(),
                    message, type + ":" + r.getId(), now);
        }
        log.info("Проверка на сроковете: {} нови известия", created);
    }

    // След записано връщане проверява дали клиентът е станал рисков.
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onReturn(RentalReturned event) {
        checkRisk(event.clientId(), event.rentalId());
    }

    // Създава едно известие, докато клиентът остава рисков.
    public void checkRisk(Long clientId, Long rentalId) {
        Client client = clients.findById(clientId).orElseThrow();
        String key = Type.RISKY_CLIENT + ":" + clientId;
        var risk = risks.assess(clientId);
        if (!risk.risky()) {
            notifications.release(key);
            return;
        }
        notifications.addOnce(client.getCompany().getId(), Type.RISKY_CLIENT.name(), rentalId, clientId,
                client.getFullName() + " е рисков клиент. " + String.join(", ", risk.reasons()) + ".", key,
                clock.instant());
    }
}
