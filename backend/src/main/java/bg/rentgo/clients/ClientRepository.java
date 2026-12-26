package bg.rentgo.clients;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByIdAndCompanyId(Long id, Long companyId);

    Optional<Client> findByCompanyIdAndLicenceNumber(Long companyId, String licenceNumber);

    @Query("""
            select c from Client c where c.company.id = :companyId
              and (lower(c.fullName) like :pattern or lower(c.licenceNumber) like :pattern
                   or replace(c.phone, ' ', '') like :pattern)
            order by c.active desc, c.fullName""")
    List<Client> search(Long companyId, String pattern);
}
