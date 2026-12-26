package bg.rentgo.pricing;

import bg.rentgo.common.CarClass;
import bg.rentgo.companies.Company;
import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class ClassRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Company company;
    @Enumerated(EnumType.STRING)
    private CarClass carClass;
    private BigDecimal pricePerDay;
    private BigDecimal pricePerKm;
}
