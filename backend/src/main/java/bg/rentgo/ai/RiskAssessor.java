package bg.rentgo.ai;

import java.util.List;
import java.util.Optional;

/** Начин за оценка на риска. Правилата и обученият модел са отделни реализации. */
public interface RiskAssessor {

    record Opinion(boolean risky, List<String> reasons, Double probability) {
    }

    // Връща празен резултат, когато няма достатъчно данни за мнение.
    Optional<Opinion> assess(ClientHistory history);
}
