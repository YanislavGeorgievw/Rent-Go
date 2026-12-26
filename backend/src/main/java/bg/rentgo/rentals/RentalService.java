package bg.rentgo.rentals;

import bg.rentgo.cars.Car;
import bg.rentgo.cars.CarService;
import bg.rentgo.clients.Client;
import bg.rentgo.clients.ClientService;
import bg.rentgo.common.ApiException;
import bg.rentgo.pricing.ClassRate;
import bg.rentgo.pricing.PriceBreakdown;
import bg.rentgo.pricing.PriceCalculator;
import bg.rentgo.pricing.RateService;
import bg.rentgo.rentals.RentalRequests.*;
import bg.rentgo.users.AppUser;
import bg.rentgo.users.CurrentUser;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RentalService {

    private static final Logger log = LogManager.getLogger(RentalService.class);

    private final RentalRepository rentals;
    private final ProtocolRepository protocols;
    private final ClientRatingRepository ratings;
    private final CarService cars;
    private final ClientService clients;
    private final RateService rates;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    // Връща всички отдавания на фирмата, най-новите първи.
    @Transactional(readOnly = true)
    public List<RentalSummary> list() {
        Instant now = clock.instant();
        return rentals.findByCompanyIdOrderByStartAtDesc(currentUser.companyId()).stream()
                .map(r -> RentalSummary.from(r, now)).toList();
    }

    // Връща едно отдаване с протоколите и оценката.
    @Transactional(readOnly = true)
    public RentalDetails details(Long id) {
        Rental r = get(id);
        ClientRating rating = ratings.findByRentalId(id).orElse(null);
        return new RentalDetails(RentalSummary.from(r, clock.instant()), r.getCompany().getName(),
                r.getClient().getLicenceNumber(), r.getStartKm(), r.getEndKm(), r.getDayRate(), r.getKmRate(),
                r.getDays(), r.getDamagesTotal(), r.getReturnedBy() == null ? null : r.getReturnedBy().getFullName(),
                rating == null ? null : rating.getScore(), rating == null ? null : rating.getComment(),
                protocols.findByRentalId(id).stream().sorted(Comparator.comparing(Protocol::getType))
                        .map(RentalDetails.ProtocolView::from).toList());
    }

    // Намира отдаване на собствената фирма.
    @Transactional(readOnly = true)
    public Rental get(Long id) {
        return rentals.findByIdAndCompanyId(id, currentUser.companyId()).orElseThrow(RentalService::missing);
    }

    // Отдава автомобил и записва опис протокола в една транзакция.
    public RentalDetails issue(IssueRequest request) {
        Instant now = clock.instant();
        Client client = clients.get(request.clientId());
        Car car = cars.get(request.carId());
        if (!client.isActive()) {
            throw ApiException.conflict("clientId", "Клиентът е деактивиран.");
        }
        if (!car.isActive()) {
            throw ApiException.conflict("carId", "Автомобилът е деактивиран.");
        }
        if (!request.plannedEnd().isAfter(now)) {
            throw ApiException.invalid("plannedEnd", "Срокът трябва да е в бъдещето.");
        }
        ClassRate rate = rates.find(car.getCarClass())
                .orElseThrow(() -> ApiException.conflict("carId", "Няма зададена цена за класа на автомобила."));
        if (rentals.existsByCarIdAndStatus(car.getId(), RentalStatus.ACTIVE)) {
            throw alreadyRented();
        }

        AppUser operator = currentUser.get();
        Rental rental = new Rental();
        rental.setCompany(car.getCompany());
        rental.setCar(car);
        rental.setClient(client);
        rental.setIssuedBy(operator);
        rental.setStartAt(now);
        rental.setPlannedEnd(request.plannedEnd());
        rental.setStartKm(car.getMileage());
        rental.setDayRate(rate.getPricePerDay());
        rental.setKmRate(rate.getPricePerKm());
        try {
            rentals.saveAndFlush(rental);
        } catch (DataIntegrityViolationException e) {
            // Друг оператор е отдал автомобила в същия момент.
            throw alreadyRented();
        }
        saveProtocol(rental, ProtocolType.ISSUE, car.getMileage(), request.protocol(), operator, now);
        log.info("Отдаване {}: автомобил {}, клиент {}, оператор {}", rental.getId(), car.getId(), client.getId(),
                operator.getId());
        return details(rental.getId());
    }

    // Изчислява цената към момента, без да записва нищо.
    @Transactional(readOnly = true)
    public PriceBreakdown preview(Long id, PreviewRequest request) {
        Rental rental = get(id);
        requireActive(rental);
        return price(rental, clock.instant(), request.endKm(), request.damages());
    }

    // Приключва отдаването: цена, оценка, пробег и при проблем нов протокол.
    public RentalDetails returnCar(Long id, ReturnRequest request) {
        Rental rental = rentals.findForReturn(id, currentUser.companyId()).orElseThrow(RentalService::missing);
        requireActive(rental);
        boolean problems = request.status() == ReturnStatus.PROBLEMS;
        ProtocolInput input = request.protocol();
        if (problems && (input == null || input.notes().isBlank() && input.damages().isEmpty())) {
            throw ApiException.invalid("protocol", "При проблем опишете състоянието в нов опис протокол.");
        }
        if (!problems && input != null && !input.damages().isEmpty()) {
            throw ApiException.invalid("status", "Има въведени щети. Изберете връщане с проблеми.");
        }

        Instant now = clock.instant();
        AppUser operator = currentUser.get();
        BigDecimal damages = problems
                ? input.damages().stream().map(DamageInput::cost).reduce(BigDecimal.ZERO, BigDecimal::add)
                : BigDecimal.ZERO;
        PriceBreakdown price = price(rental, now, request.endKm(), damages);
        rental.close(now, request.endKm(), request.status(), price, operator);
        rental.getCar().setMileage(request.endKm());
        if (problems) {
            saveProtocol(rental, ProtocolType.RETURN, request.endKm(), input, operator, now);
        }

        ClientRating rating = new ClientRating();
        rating.setRental(rental);
        rating.setScore(request.score());
        rating.setComment(request.comment() == null ? "" : request.comment().strip());
        ratings.save(rating);
        rentals.flush();

        events.publishEvent(new RentalReturned(rental.getId(), rental.getClient().getId()));
        log.info("Връщане {}: състояние {}, цена {}, оператор {}", id, request.status(), price.total(),
                operator.getId());
        return details(id);
    }

    // История на клиента за модула за оценка на риска.
    @Transactional(readOnly = true)
    public List<FinishedRental> finishedForClient(Long clientId) {
        return rentals.finishedForClient(clientId);
    }

    // Автомобили на фирмата, заети в дадения период.
    @Transactional(readOnly = true)
    public List<Long> occupiedCarIds(Instant from, Instant to) {
        return rentals.occupiedCarIds(currentUser.companyId(), from, to, clock.instant());
    }

    // Активни отдавания от всички фирми, чийто срок е преди дадения момент.
    @Transactional(readOnly = true)
    public List<Rental> activeEndingBefore(Instant limit) {
        return rentals.findByStatusAndPlannedEndBefore(RentalStatus.ACTIVE, limit);
    }

    // Общо изчисление за прегледа и за окончателната цена.
    private PriceBreakdown price(Rental rental, Instant end, int endKm, BigDecimal damages) {
        if (endKm < rental.getStartKm()) {
            throw ApiException.invalid("endKm", "Крайният пробег е под началния (" + rental.getStartKm() + " км).");
        }
        return PriceCalculator.calculate(rental.getStartAt(), end, endKm - rental.getStartKm(), rental.getDayRate(),
                rental.getKmRate(), damages);
    }

    // Записва опис протокол заедно с щетите.
    private void saveProtocol(Rental rental, ProtocolType type, int mileage, ProtocolInput input, AppUser operator,
            Instant now) {
        Protocol protocol = new Protocol();
        protocol.setRental(rental);
        protocol.setType(type);
        protocol.setMileage(mileage);
        protocol.setFuelLevel(input.fuelLevel());
        protocol.setNotes(input.notes().strip());
        protocol.setCreatedBy(operator);
        protocol.setCreatedAt(now);
        for (DamageInput d : input.damages()) {
            ProtocolDamage damage = new ProtocolDamage();
            damage.setProtocol(protocol);
            damage.setPart(d.part().strip());
            damage.setDescription(d.description().strip());
            damage.setCost(d.cost());
            protocol.getDamages().add(damage);
        }
        protocols.saveAndFlush(protocol);
    }

    private static void requireActive(Rental rental) {
        if (rental.getStatus() != RentalStatus.ACTIVE) {
            throw ApiException.conflict("Автомобилът вече е върнат.");
        }
    }

    private static ApiException alreadyRented() {
        return ApiException.conflict("carId", "Автомобилът току-що беше отдаден. Изберете друг.");
    }

    private static ApiException missing() {
        return ApiException.notFound("Отдаването не е намерено.");
    }
}
