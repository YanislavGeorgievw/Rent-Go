package bg.rentgo.users;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    @EntityGraph(attributePaths = "company")
    Optional<AppUser> findByUsername(String username);

    @EntityGraph(attributePaths = "company")
    Optional<AppUser> findWithCompanyById(Long id);

    @EntityGraph(attributePaths = "company")
    List<AppUser> findByRoleOrderByFullName(Role role);

    boolean existsByRole(Role role);
}
