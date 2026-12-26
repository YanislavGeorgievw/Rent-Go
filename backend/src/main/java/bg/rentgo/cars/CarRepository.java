package bg.rentgo.cars;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CarRepository extends JpaRepository<Car, Long>, JpaSpecificationExecutor<Car> {

    Optional<Car> findByIdAndCompanyId(Long id, Long companyId);

    Optional<Car> findByPlate(String plate);
}
