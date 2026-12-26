package bg.rentgo.cars;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CarPhotoRepository extends JpaRepository<CarPhoto, Long> {

    Optional<CarPhoto> findByIdAndCarIdAndCarCompanyId(Long id, Long carId, Long companyId);

    long countByCarId(Long carId);
}
