package bg.rentgo.cars;

import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Филтри за търсене. Празните стойности не ограничават резултата. */
public record CarFilter(CarClass carClass, CarCategory category, Boolean smoker, Fuel fuel,
                        Transmission transmission, Integer minSeats, Boolean active, String search) {

    // Превръща филтрите в заявка, ограничена до фирмата.
    Specification<Car> toSpecification(Long companyId) {
        return (car, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.equal(car.get("company").get("id"), companyId));
            if (carClass != null) all.add(cb.equal(car.get("carClass"), carClass));
            if (category != null) all.add(cb.equal(car.get("category"), category));
            if (smoker != null) all.add(cb.equal(car.get("smoker"), smoker));
            if (fuel != null) all.add(cb.equal(car.get("fuel"), fuel));
            if (transmission != null) all.add(cb.equal(car.get("transmission"), transmission));
            if (minSeats != null) all.add(cb.ge(car.get("seats"), minSeats));
            if (active != null) all.add(cb.equal(car.get("active"), active));
            if (search != null && !search.isBlank()) {
                String text = "%" + search.strip().toLowerCase().replaceAll("[%_\\\\]", "") + "%";
                String plate = "%" + Plates.normalize(search).replaceAll("[%_\\\\]", "") + "%";
                var name = cb.concat(cb.concat(cb.lower(car.get("brand")), " "), cb.lower(car.get("model")));
                all.add(cb.or(cb.like(name, text), cb.like(car.get("plate"), plate)));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
    }
}
