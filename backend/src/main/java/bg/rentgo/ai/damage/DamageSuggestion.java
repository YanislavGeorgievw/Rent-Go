package bg.rentgo.ai.damage;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Предположение на модела. Не влияе на цената, докато операторът не го потвърди и не въведе стойност. */
@Entity
@Getter
@Setter
public class DamageSuggestion {

    public enum Status { NEW, CONFIRMED, REJECTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private DamagePhoto photo;
    private String part;
    private String description;
    @Enumerated(EnumType.STRING)
    private Status status = Status.NEW;
}
