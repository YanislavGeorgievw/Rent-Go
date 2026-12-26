package bg.rentgo.rentals;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface RentalRepository extends JpaRepository<Rental, Long> {

    @EntityGraph(attributePaths = {"car", "client", "issuedBy", "returnedBy"})
    Optional<Rental> findByIdAndCompanyId(Long id, Long companyId);

    @EntityGraph(attributePaths = {"car", "client", "issuedBy"})
    List<Rental> findByCompanyIdOrderByStartAtDesc(Long companyId);

    @EntityGraph(attributePaths = {"car", "client", "company"})
    List<Rental> findByStatusAndPlannedEndBefore(RentalStatus status, Instant limit);

    boolean existsByCarIdAndStatus(Long carId, RentalStatus status);

    // Заключва реда, за да не може едно отдаване да се приключи два пъти.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Rental r where r.id = :id and r.company.id = :companyId")
    Optional<Rental> findForReturn(Long id, Long companyId);

    @Query("""
            select new bg.rentgo.rentals.FinishedRental(r.plannedEnd, r.actualEnd, r.late, r.returnStatus, g.score)
            from Rental r join ClientRating g on g.rental = r
            where r.client.id = :clientId and r.status = bg.rentgo.rentals.RentalStatus.RETURNED
            order by r.actualEnd""")
    List<FinishedRental> finishedForClient(Long clientId);

    // Автомобили, заети в периода. Просроченият автомобил се брои за зает.
    @Query("""
            select r.car.id from Rental r where r.company.id = :companyId and r.startAt < :to
              and (r.status = bg.rentgo.rentals.RentalStatus.ACTIVE and (r.plannedEnd > :from or r.plannedEnd < :now)
                   or r.actualEnd > :from)""")
    List<Long> occupiedCarIds(Long companyId, Instant from, Instant to, Instant now);
}
