package bg.rentgo.ai;

import bg.rentgo.rentals.FinishedRental;
import java.util.List;

/** Обобщена история на клиента, от която се оценява рискът. */
public record ClientHistory(int finished, double averageRating, int lateReturns, int damagedReturns,
                            double averageDelayHours) {

    public static ClientHistory of(List<FinishedRental> rentals) {
        return new ClientHistory(rentals.size(),
                rentals.stream().mapToInt(FinishedRental::score).average().orElse(0),
                (int) rentals.stream().filter(FinishedRental::late).count(),
                (int) rentals.stream().filter(FinishedRental::damaged).count(),
                rentals.stream().mapToDouble(FinishedRental::delayHours).average().orElse(0));
    }

    public double lateShare() {
        return finished == 0 ? 0 : (double) lateReturns / finished;
    }

    public double damageShare() {
        return finished == 0 ? 0 : (double) damagedReturns / finished;
    }
}
