package bg.rentgo.rentals;

import bg.rentgo.cars.Car;
import bg.rentgo.clients.Client;
import bg.rentgo.companies.Company;
import bg.rentgo.pricing.PriceBreakdown;
import bg.rentgo.users.AppUser;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Rental {

    /** Връщане до един час след срока не се брои за закъснение. */
    public static final Duration LATE_GRACE = Duration.ofHours(1);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Company company;
    @ManyToOne(fetch = FetchType.LAZY)
    private Car car;
    @ManyToOne(fetch = FetchType.LAZY)
    private Client client;
    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser issuedBy;
    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser returnedBy;
    private Instant startAt;
    private Instant plannedEnd;
    private Instant actualEnd;
    private int startKm;
    private Integer endKm;
    private BigDecimal dayRate;
    private BigDecimal kmRate;
    private Integer days;
    private BigDecimal damagesTotal;
    private BigDecimal totalPrice;
    private boolean late;
    @Enumerated(EnumType.STRING)
    private RentalStatus status = RentalStatus.ACTIVE;
    @Enumerated(EnumType.STRING)
    private ReturnStatus returnStatus;

    // Приключва отдаването и записва окончателната цена.
    public void close(Instant end, int finalKm, ReturnStatus result, PriceBreakdown price, AppUser operator) {
        actualEnd = end;
        endKm = finalKm;
        returnStatus = result;
        days = price.days();
        damagesTotal = price.damagesAmount();
        totalPrice = price.total();
        late = end.isAfter(plannedEnd.plus(LATE_GRACE));
        returnedBy = operator;
        status = RentalStatus.RETURNED;
    }

    // Срокът е минал, а автомобилът още не е върнат.
    public boolean isOverdue(Instant now) {
        return status == RentalStatus.ACTIVE && now.isAfter(plannedEnd);
    }
}
