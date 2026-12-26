package bg.rentgo.clients;

import bg.rentgo.companies.Company;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Company company;
    private String fullName;
    private String licenceNumber;
    private String phone;
    private String email;
    private boolean active = true;
    private Instant createdAt;
}
