package bg.rentgo.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

/** Изчислява цената на наема. Не зависи от Spring и от базата. */
public final class PriceCalculator {

    private static final long DAY_SECONDS = Duration.ofDays(1).toSeconds();

    private PriceCalculator() {
    }

    // цена = дни × цена на ден + километри × цена на километър + щети
    public static PriceBreakdown calculate(Instant start, Instant end, int kilometres, BigDecimal pricePerDay,
            BigDecimal pricePerKm, BigDecimal damages) {
        if (kilometres < 0 || damages.signum() < 0) {
            throw new IllegalArgumentException("Километрите и щетите не могат да са отрицателни");
        }
        int days = startedDays(start, end);
        BigDecimal daysAmount = money(pricePerDay.multiply(BigDecimal.valueOf(days)));
        BigDecimal kmAmount = money(pricePerKm.multiply(BigDecimal.valueOf(kilometres)));
        BigDecimal damagesAmount = money(damages);
        return new PriceBreakdown(days, kilometres, daysAmount, kmAmount, damagesAmount,
                daysAmount.add(kmAmount).add(damagesAmount));
    }

    // Всяко започнато денонощие е един ден, но не по-малко от един.
    static int startedDays(Instant start, Instant end) {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("Краят е преди началото");
        }
        long seconds = Duration.between(start, end).toSeconds();
        return (int) Math.max(1, Math.ceilDiv(seconds, DAY_SECONDS));
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
