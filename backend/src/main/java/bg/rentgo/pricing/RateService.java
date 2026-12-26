package bg.rentgo.pricing;

import bg.rentgo.common.CarClass;
import bg.rentgo.users.CurrentUser;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RateService {

    private final ClassRateRepository rates;
    private final CurrentUser currentUser;

    // Връща цените на собствената фирма.
    @Transactional(readOnly = true)
    public List<RateResponse> list() {
        return rates.findByCompanyId(currentUser.companyId()).stream().map(RateResponse::from).toList();
    }

    // Намира цената за даден клас.
    @Transactional(readOnly = true)
    public Optional<ClassRate> find(CarClass carClass) {
        return rates.findByCompanyIdAndCarClass(currentUser.companyId(), carClass);
    }

    // Задава цената за клас. Вече отдадените автомобили запазват старата цена.
    public RateResponse set(CarClass carClass, RateRequest request) {
        ClassRate rate = find(carClass).orElseGet(() -> {
            ClassRate created = new ClassRate();
            created.setCompany(currentUser.get().getCompany());
            created.setCarClass(carClass);
            return created;
        });
        rate.setPricePerDay(request.pricePerDay());
        rate.setPricePerKm(request.pricePerKm());
        return RateResponse.from(rates.save(rate));
    }
}
