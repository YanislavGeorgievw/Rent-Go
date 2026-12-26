package bg.rentgo.users;

import bg.rentgo.companies.Company;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    private String passwordHash;
    private String fullName;
    @Enumerated(EnumType.STRING)
    private Role role;
    @ManyToOne(fetch = FetchType.LAZY)
    private Company company;
    private boolean active = true;

    // Потребителят може да влиза, ако той и фирмата му са активни.
    public boolean canLogIn() {
        return active && (company == null || company.isActive());
    }
}
