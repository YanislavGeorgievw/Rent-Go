package bg.rentgo.ai.damage;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface DamagePhotoRepository extends JpaRepository<DamagePhoto, Long> {

    @EntityGraph(attributePaths = "suggestions")
    List<DamagePhoto> findByRentalIdOrderById(Long rentalId);

    long countByRentalId(Long rentalId);

    @Query("select s from DamageSuggestion s join fetch s.photo where s.id = :id")
    Optional<DamageSuggestion> findSuggestion(Long id);

    // Незавършен анализ не продължава след рестартиране.
    @Transactional
    @Modifying
    @Query("update DamagePhoto p set p.status = bg.rentgo.ai.damage.DamagePhoto.Status.FAILED "
            + "where p.status = bg.rentgo.ai.damage.DamagePhoto.Status.PENDING")
    void failUnfinished();
}
