package bg.rentgo.ai.damage;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Снимка на автомобила при връщане и състоянието на анализа ѝ. */
@Entity
@Getter
@Setter
public class DamagePhoto {

    public enum Status { PENDING, DONE, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long rentalId;
    private String fileName;
    private String contentType;
    @Enumerated(EnumType.STRING)
    private Status status;
    private Instant createdAt;
    @OneToMany(mappedBy = "photo", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<DamageSuggestion> suggestions = new ArrayList<>();
}
