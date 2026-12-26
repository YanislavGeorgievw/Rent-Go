package bg.rentgo.ai;

/**
 * Превръща историята на клиента във входа на модела. Обучението и системата използват едно и също.
 * Ред: брой наеми, средна оценка, дял закъснения, дял щети, средно закъснение в часове.
 */
public final class RiskFeatures {

    public static final int MIN_RENTALS = 3;

    private RiskFeatures() {
    }

    // Средното закъснение се ограничава до три дни, за да не го изкривяват единични случаи.
    public static double[] of(ClientHistory h) {
        return new double[]{Math.min(h.finished(), 20), h.averageRating(), h.lateShare(), h.damageShare(),
                Math.min(h.averageDelayHours(), 72)};
    }
}
