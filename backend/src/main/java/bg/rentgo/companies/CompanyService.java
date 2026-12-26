package bg.rentgo.companies;

import bg.rentgo.common.ApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CompanyService {

    private final CompanyRepository companies;

    // Връща всички фирми, подредени по име.
    @Transactional(readOnly = true)
    public List<CompanyResponse> list() {
        return companies.findAllByOrderByName().stream().map(CompanyResponse::from).toList();
    }

    // Намира фирма или съобщава, че липсва.
    @Transactional(readOnly = true)
    public Company get(Long id) {
        return companies.findById(id).orElseThrow(() -> ApiException.notFound("Фирмата не е намерена."));
    }

    // Създава нова фирма.
    public CompanyResponse create(CompanyRequest request) {
        return save(new Company(), request);
    }

    // Променя данните на фирма.
    public CompanyResponse update(Long id, CompanyRequest request) {
        return save(get(id), request);
    }

    // Активира или деактивира фирма, без да изтрива историята ѝ.
    public CompanyResponse setActive(Long id, boolean active) {
        Company company = get(id);
        company.setActive(active);
        return CompanyResponse.from(company);
    }

    // Проверява за повтарящ се ЕИК и записва данните.
    private CompanyResponse save(Company company, CompanyRequest request) {
        companies.findByRegistrationNumber(request.registrationNumber())
                .filter(other -> !other.getId().equals(company.getId()))
                .ifPresent(other -> {
                    throw ApiException.conflict("registrationNumber", "Вече има фирма с този ЕИК.");
                });
        company.setName(request.name().strip());
        company.setRegistrationNumber(request.registrationNumber());
        company.setAddress(request.address().strip());
        company.setPhone(request.phone().strip());
        return CompanyResponse.from(companies.save(company));
    }
}
