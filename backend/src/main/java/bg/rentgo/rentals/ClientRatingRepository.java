package bg.rentgo.rentals;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRatingRepository extends JpaRepository<ClientRating, Long> {

    Optional<ClientRating> findByRentalId(Long rentalId);
}
