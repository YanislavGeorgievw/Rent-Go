package bg.rentgo.notifications;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop100ByCompanyIdOrderByCreatedAtDescIdDesc(Long companyId);

    // Базата пропуска повторно известие за същото събитие.
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into notification (company_id, type, rental_id, client_id, message, event_key, created_at)
            values (:companyId, :type, :rentalId, :clientId, :message, :eventKey, :now)
            on conflict (event_key) do nothing""")
    int addOnce(Long companyId, String type, Long rentalId, Long clientId, String message, String eventKey,
            Instant now);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.companyId = :companyId and n.readAt is null "
            + "and (:id is null or n.id = :id)")
    int markRead(Long companyId, Long id, Instant now);

    // Освобождава ключа, за да може клиентът да бъде отбелязан отново, ако пак стане рисков.
    @Modifying
    @Query("update Notification n set n.eventKey = concat(n.eventKey, ':', cast(n.id as string)) "
            + "where n.eventKey = :eventKey")
    void release(String eventKey);
}
