package bg.rentgo.notifications;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Notification {

    public enum Type { EXPIRING, EXPIRED, RISKY_CLIENT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long companyId;
    @Enumerated(EnumType.STRING)
    private Type type;
    private Long rentalId;
    private Long clientId;
    private String message;
    private String eventKey;
    private Instant createdAt;
    private Instant readAt;
}
