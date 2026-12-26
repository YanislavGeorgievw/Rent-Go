package bg.rentgo.ai;

import bg.rentgo.rentals.RentalService;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RiskService {

    private final List<RiskAssessor> assessors;
    private final RentalService rentals;

    // Клиентът е рисков, ако поне един от начините за оценка го посочи.
    public RiskResult assess(Long clientId) {
        ClientHistory history = ClientHistory.of(rentals.finishedForClient(clientId));
        boolean risky = false;
        Double probability = null;
        List<String> reasons = new ArrayList<>();
        for (RiskAssessor assessor : assessors) {
            var opinion = assessor.assess(history).orElse(null);
            if (opinion == null) {
                continue;
            }
            risky |= opinion.risky();
            // Причините на модела се показват само ако правилата не са дали свои.
            if (opinion.risky() && reasons.isEmpty()) {
                reasons.addAll(opinion.reasons());
            }
            if (opinion.probability() != null) {
                probability = opinion.probability();
            }
        }
        return new RiskResult(risky, reasons, probability, history.finished(),
                history.averageRating(), history.lateReturns(), history.damagedReturns());
    }
}
