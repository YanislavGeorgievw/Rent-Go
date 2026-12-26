package bg.rentgo.ai.recommendation;

import bg.rentgo.cars.CarFilter;
import bg.rentgo.cars.CarResponse;
import bg.rentgo.cars.CarService;
import bg.rentgo.common.ApiException;
import bg.rentgo.common.CarClass;
import bg.rentgo.pricing.RateResponse;
import bg.rentgo.pricing.RateService;
import bg.rentgo.rentals.RentalService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private static final Logger log = LogManager.getLogger(RecommendationService.class);

    private final ModelInterpreter model;
    private final KeywordInterpreter keywords;
    private final CarService cars;
    private final RateService rates;
    private final RentalService rentals;
    private final Clock clock;

    /** Начинът, по който е разпознат текстът. Показва се на оператора. */
    public enum Source { MODEL, KEYWORDS }

    public record Interpretation(CarNeeds needs, Source source) {
    }

    public record Suggestion(CarResponse car, BigDecimal pricePerDay, BigDecimal pricePerKm) {
    }

    // Разпознава желанията. Ако моделът не отговори, се използват ключовите думи.
    public Interpretation interpret(String text) {
        if (model.isEnabled()) {
            try {
                return new Interpretation(model.interpret(text), Source.MODEL);
            } catch (RuntimeException e) {
                log.warn("Езиковият модел не отговори, използват се ключови думи: {}", e.getMessage());
            }
        }
        return new Interpretation(keywords.interpret(text), Source.KEYWORDS);
    }

    // Избира от базата само реални, активни и свободни автомобили с цена, най-евтините първи.
    public List<Suggestion> find(CarNeeds needs, Instant until) {
        Instant now = clock.instant();
        if (!until.isAfter(now)) {
            throw ApiException.invalid("until", "Срокът трябва да е в бъдещето.");
        }
        Map<CarClass, RateResponse> prices = rates.list().stream()
                .collect(Collectors.toMap(RateResponse::carClass, Function.identity()));
        Set<Long> occupied = new HashSet<>(rentals.occupiedCarIds(now, until));
        CarFilter filter = new CarFilter(needs.carClass(), needs.category(), needs.smoker(), needs.fuel(),
                needs.transmission(), needs.minSeats(), true, null);
        return cars.search(filter).stream()
                .filter(c -> !occupied.contains(c.id()) && prices.containsKey(c.carClass()))
                .map(c -> new Suggestion(c, prices.get(c.carClass()).pricePerDay(),
                        prices.get(c.carClass()).pricePerKm()))
                .filter(s -> needs.maxPricePerDay() == null || s.pricePerDay().compareTo(needs.maxPricePerDay()) <= 0)
                .sorted(Comparator.comparing(Suggestion::pricePerDay)).toList();
    }
}
