package bg.rentgo.pricing;

import bg.rentgo.common.CarClass;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassRateRepository extends JpaRepository<ClassRate, Long> {

    List<ClassRate> findByCompanyId(Long companyId);

    Optional<ClassRate> findByCompanyIdAndCarClass(Long companyId, CarClass carClass);
}
