package bg.rentgo.ai;

import java.util.List;

/** Обща оценка. Вероятността липсва, когато историята е твърде кратка. */
public record RiskResult(boolean risky, List<String> reasons, Double probability, int finishedRentals,
                         double averageRating, int lateReturns, int damagedReturns) {
}
