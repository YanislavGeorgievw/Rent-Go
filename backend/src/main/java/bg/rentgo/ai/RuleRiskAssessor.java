package bg.rentgo.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Ясни правила с прагове от конфигурацията. */
@Component
@Order(1)
public class RuleRiskAssessor implements RiskAssessor {

    private final double maxAverage;
    private final int minDamaged;
    private final int minLate;

    public RuleRiskAssessor(@Value("${rentgo.risk.max-average-rating}") double maxAverage,
            @Value("${rentgo.risk.min-damaged-returns}") int minDamaged,
            @Value("${rentgo.risk.min-late-returns}") int minLate) {
        this.maxAverage = maxAverage;
        this.minDamaged = minDamaged;
        this.minLate = minLate;
    }

    // Достатъчно е да е изпълнено едно от правилата.
    @Override
    public Optional<Opinion> assess(ClientHistory h) {
        List<String> reasons = new ArrayList<>();
        if (h.finished() > 0 && h.averageRating() <= maxAverage) {
            reasons.add(String.format(Locale.of("bg"), "Средна оценка %.1f от 5", h.averageRating()));
        }
        if (h.damagedReturns() >= minDamaged) {
            reasons.add(h.damagedReturns() + " връщания с щети");
        }
        if (h.lateReturns() >= minLate) {
            reasons.add(h.lateReturns() + " закъснели връщания");
        }
        return Optional.of(new Opinion(!reasons.isEmpty(), reasons, null));
    }
}
