package bg.rentgo.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PriceCalculatorTest {

    private static final Instant START = Instant.parse("2026-12-01T09:00:00Z");

    private PriceBreakdown price(Duration duration, int km, String damages) {
        return PriceCalculator.calculate(START, START.plus(duration), km, new BigDecimal("50.00"),
                new BigDecimal("0.20"), new BigDecimal(damages));
    }

    @ParameterizedTest
    @CsvSource({"PT0S,1", "PT3H,1", "PT24H,1", "PT24H1S,2", "PT24H1M,2", "PT48H,2", "PT240H,10"})
    void everyStartedDayCounts(Duration duration, int days) {
        assertThat(price(duration, 0, "0").days()).isEqualTo(days);
    }

    @Test
    void documentedExample() {
        PriceBreakdown p = price(Duration.ofDays(3), 200, "80");
        assertThat(p.daysAmount()).isEqualByComparingTo("150.00");
        assertThat(p.kilometresAmount()).isEqualByComparingTo("40.00");
        assertThat(p.damagesAmount()).isEqualByComparingTo("80.00");
        assertThat(p.total()).isEqualByComparingTo("270.00");
    }

    @Test
    void withoutKilometresAndDamagesOnlyDaysArePaid() {
        assertThat(price(Duration.ofDays(2), 0, "0").total()).isEqualByComparingTo("100.00");
    }

    @Test
    void impossibleValuesAreRefused() {
        assertThatThrownBy(() -> price(Duration.ofDays(1), -1, "0")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(Duration.ofDays(1), 0, "-1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(Duration.ofDays(-1), 0, "0")).isInstanceOf(IllegalArgumentException.class);
    }
}
