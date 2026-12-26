package bg.rentgo.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import bg.rentgo.ai.training.RiskModelTrainer;
import bg.rentgo.ai.training.SimulatedClients;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

class RiskModelTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final ModelRiskAssessor assessor = new ModelRiskAssessor(new ClassPathResource("ai/risk-model.json"), json);

    @Test
    void knownInputGivesKnownProbability() {
        var model = new LogisticModel(new double[]{1}, new double[]{2}, new double[]{3}, 0, 0.5);
        assertThat(model.predict(new double[]{1})).isEqualTo(0.5);
        assertThat(model.predict(new double[]{3})).isCloseTo(0.952574, within(1e-6));
    }

    @Test
    void trainingLearnsTheRightDirection() {
        double[][] x = {{0}, {1}, {2}, {8}, {9}, {10}};
        boolean[] y = {false, false, false, true, true, true};
        var model = LogisticModel.train(x, y, 2000, 0.5, 0.001);
        assertThat(model.predict(new double[]{1})).isLessThan(0.1);
        assertThat(model.predict(new double[]{9})).isGreaterThan(0.9);
    }

    @Test
    void simulatedDataIsRepeatableAndEveryClientAppearsOnce() {
        var first = SimulatedClients.generate(500, 7);
        assertThat(first).isEqualTo(SimulatedClients.generate(500, 7));
        assertThat(first).isNotEqualTo(SimulatedClients.generate(500, 8));
        assertThat(first.stream().map(SimulatedClients.Example::client).distinct().count()).isEqualTo(500);
    }

    @Test
    void savedModelIsTheTrainedOneAndIsNotWorseThanTheRules() throws Exception {
        var result = RiskModelTrainer.run();
        var saved = json.readValue(new ClassPathResource("ai/risk-model.json").getInputStream(), LogisticModel.class);
        assertThat(saved.weights()).containsExactly(result.model().weights(), within(1e-9));
        assertThat(saved.threshold()).isEqualTo(result.model().threshold());
        assertThat(result.auc()).isGreaterThan(0.7);
        assertThat(result.balancedMetrics().f1()).isGreaterThan(result.ruleMetrics().f1());
    }

    @Test
    void shortHistoryGivesNoPrediction() {
        assertThat(assessor.assess(new ClientHistory(2, 1, 2, 2, 30))).isEmpty();
        assertThat(assessor.assess(new ClientHistory(3, 5, 0, 0, 0))).isPresent();
    }

    @Test
    void worseHistoryMeansHigherRisk() {
        var good = assessor.assess(new ClientHistory(6, 4.9, 0, 0, 0)).orElseThrow();
        var bad = assessor.assess(new ClientHistory(6, 2, 5, 4, 25)).orElseThrow();
        assertThat(good.risky()).isFalse();
        assertThat(good.reasons()).isEmpty();
        assertThat(bad.risky()).isTrue();
        assertThat(bad.reasons()).isNotEmpty();
        assertThat(bad.probability()).isGreaterThan(good.probability());
    }

    @Test
    void missingOrBrokenModelLeavesOnlyTheRules() {
        var history = new ClientHistory(6, 2, 5, 4, 25);
        assertThat(new ModelRiskAssessor(new ClassPathResource("ai/none.json"), json).assess(history)).isEmpty();
        assertThat(new ModelRiskAssessor(new ByteArrayResource("{".getBytes()), json).assess(history)).isEmpty();
    }
}
