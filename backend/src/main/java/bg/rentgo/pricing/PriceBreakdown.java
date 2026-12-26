package bg.rentgo.pricing;

import java.math.BigDecimal;

/** Крайната цена и частите, от които се получава. */
public record PriceBreakdown(int days, int kilometres, BigDecimal daysAmount, BigDecimal kilometresAmount,
                             BigDecimal damagesAmount, BigDecimal total) {
}
