package bg.rentgo.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import bg.rentgo.ai.RiskAssessor.Opinion;
import bg.rentgo.rentals.RentalService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RiskServiceTest {

    // Обединява две мнения без база от данни.
    private RiskResult combine(Opinion rules, Opinion model) {
        RentalService rentals = mock(RentalService.class);
        when(rentals.finishedForClient(any())).thenReturn(List.of());
        return new RiskService(List.of(h -> Optional.ofNullable(rules), h -> Optional.ofNullable(model)), rentals)
                .assess(1L);
    }

    @Test
    void oneRiskyOpinionIsEnough() {
        var result = combine(new Opinion(false, List.of(), null), new Opinion(true, List.of("А"), 0.8));
        assertThat(result.risky()).isTrue();
        assertThat(result.reasons()).containsExactly("А");
        assertThat(result.probability()).isEqualTo(0.8);
    }

    @Test
    void modelReasonsAreShownOnlyWhenRulesHaveNone() {
        assertThat(combine(new Opinion(true, List.of("А"), null), new Opinion(true, List.of("А", "Б"), 0.9)).reasons())
                .containsExactly("А");
    }

    @Test
    void withoutModelOpinionThereIsNoProbability() {
        var result = combine(new Opinion(true, List.of("А"), null), null);
        assertThat(result.risky()).isTrue();
        assertThat(result.probability()).isNull();
    }
}
