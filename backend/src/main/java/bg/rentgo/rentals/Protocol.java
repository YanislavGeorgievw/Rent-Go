package bg.rentgo.rentals;

import bg.rentgo.users.AppUser;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Опис протокол за състоянието на автомобила. */
@Entity
@Getter
@Setter
public class Protocol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Rental rental;
    @Enumerated(EnumType.STRING)
    private ProtocolType type;
    private int mileage;
    private int fuelLevel;
    private String notes;
    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser createdBy;
    private Instant createdAt;
    @OneToMany(mappedBy = "protocol", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<ProtocolDamage> damages = new ArrayList<>();
}
