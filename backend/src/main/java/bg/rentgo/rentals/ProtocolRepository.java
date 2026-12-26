package bg.rentgo.rentals;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProtocolRepository extends JpaRepository<Protocol, Long> {

    @EntityGraph(attributePaths = {"damages", "createdBy"})
    List<Protocol> findByRentalId(Long rentalId);
}
