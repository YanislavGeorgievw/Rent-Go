package bg.rentgo.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RuleRiskAssessorTest {

    private final RuleRiskAssessor rules = new RuleRiskAssessor(2.5, 2, 2);

    // Стойности точно под, на и над всеки праг, както и клиент без история.
    @ParameterizedTest
    @CsvSource({"0,0,0,0,false", "3,2.4,0,0,true", "3,2.5,0,0,true", "3,2.6,0,0,false", "3,5,1,1,false",
            "3,5,2,0,true", "3,5,0,2,true", "5,5,3,3,true"})
    void thresholds(int finished, double average, int late, int damaged, boolean risky) {
        var opinion = rules.assess(new ClientHistory(finished, average, late, damaged, 0)).orElseThrow();
        assertThat(opinion.risky()).isEqualTo(risky);
        assertThat(opinion.reasons().isEmpty()).isEqualTo(!risky);
    }
}
