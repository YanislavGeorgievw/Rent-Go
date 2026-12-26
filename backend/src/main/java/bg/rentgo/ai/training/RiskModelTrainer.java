package bg.rentgo.ai.training;

import bg.rentgo.ai.ClientHistory;
import bg.rentgo.ai.LogisticModel;
import bg.rentgo.ai.RiskFeatures;
import bg.rentgo.ai.RuleRiskAssessor;
import bg.rentgo.ai.training.SimulatedClients.Example;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import tools.jackson.databind.json.JsonMapper;

/** Обучава модела за риск и записва коефициентите и резултатите. Стартира се отделно от системата. */
public final class RiskModelTrainer {

    static final long SEED = 20261226;
    static final int CLIENTS = 8000;

    public record Result(LogisticModel model, Metrics modelMetrics, Metrics balancedMetrics, double balancedThreshold, Metrics ruleMetrics, Metrics alwaysFine,
                         double auc, double ruleShare, int train, int test, double problemShare) {
    }

    private RiskModelTrainer() {
    }

    public static void main(String[] args) throws IOException {
        Result r = run();
        Path model = Path.of(args.length > 0 ? args[0] : "src/main/resources/ai/risk-model.json");
        Files.createDirectories(model.toAbsolutePath().getParent());
        Files.writeString(model, JsonMapper.builder().build().writerWithDefaultPrettyPrinter()
                .writeValueAsString(r.model()) + "\n");
        System.out.printf(Locale.US, "train=%d test=%d problems=%.3f auc=%.3f threshold=%.2f%n", r.train(), r.test(),
                r.problemShare(), r.auc(), r.model().threshold());
        print("model", r.modelMetrics());
        System.out.printf(Locale.US, "balanced threshold=%.2f%n", r.balancedThreshold());
        print("model-balanced", r.balancedMetrics());
        print("rules", r.ruleMetrics());
        print("always-fine", r.alwaysFine());
    }

    // Клиентите се делят на 75% за обучение и 25% за проверка. Няма клиент и в двете групи.
    public static Result run() {
        List<Example> all = SimulatedClients.generate(CLIENTS, SEED);
        List<Example> train = all.subList(0, CLIENTS * 3 / 4);
        List<Example> test = all.subList(CLIENTS * 3 / 4, CLIENTS);
        double[][] x = train.stream().map(e -> RiskFeatures.of(e.history())).toArray(double[][]::new);
        boolean[] y = new boolean[train.size()];
        for (int i = 0; i < y.length; i++) {
            y[i] = train.get(i).nextProblem();
        }
        LogisticModel trained = LogisticModel.train(x, y, 800, 0.5, 0.001);
        double balanced = balancedThreshold(trained, train);
        LogisticModel model = trained.withThreshold(warningThreshold(trained, train));

        RuleRiskAssessor rules = new RuleRiskAssessor(2.5, 2, 2);
        Metrics byModel = Metrics.of(test, e -> predict(model, e.history()) >= model.threshold());
        Metrics byRules = Metrics.of(test, e -> rules.assess(e.history()).orElseThrow().risky());
        double problems = (double) test.stream().filter(Example::nextProblem).count() / test.size();
        double flagged = (double) (byRules.truePositive() + byRules.falsePositive()) / test.size();
        return new Result(model, byModel, Metrics.of(test, e -> predict(model, e.history()) >= balanced), balanced, byRules, Metrics.of(test, e -> false), auc(model, test), flagged,
                train.size(), test.size(), problems);
    }

    // Граница за предупреждение: поне 70% от посочените клиенти наистина имат проблем (по данните за обучение).
    private static double warningThreshold(LogisticModel model, List<Example> train) {
        for (int i = 10; i <= 90; i++) {
            double t = i / 100.0;
            if (Metrics.of(train, e -> predict(model, e.history()) >= t).precision() >= 0.70) {
                return t;
            }
        }
        return 0.9;
    }

    // Граница с най-добър баланс, използвана само за сравнение с правилата.
    private static double balancedThreshold(LogisticModel model, List<Example> train) {
        double best = 0.5;
        double bestF1 = -1;
        for (int i = 10; i <= 80; i++) {
            double t = i / 100.0;
            double f1 = Metrics.of(train, e -> predict(model, e.history()) >= t).f1();
            if (f1 > bestF1) {
                bestF1 = f1;
                best = t;
            }
        }
        return best;
    }

    // Вероятност случаен проблемен клиент да получи по-висока оценка от случаен безпроблемен.
    private static double auc(LogisticModel model, List<Example> test) {
        double[] bad = test.stream().filter(Example::nextProblem).mapToDouble(e -> predict(model, e.history())).toArray();
        double[] good = test.stream().filter(e -> !e.nextProblem()).mapToDouble(e -> predict(model, e.history())).toArray();
        double wins = 0;
        for (double b : bad) {
            for (double g : good) {
                wins += b > g ? 1 : b == g ? 0.5 : 0;
            }
        }
        return wins / bad.length / good.length;
    }

    private static double predict(LogisticModel model, ClientHistory history) {
        return model.predict(RiskFeatures.of(history));
    }

    private static void print(String name, Metrics m) {
        System.out.printf(Locale.US, "%s: accuracy=%.3f precision=%.3f recall=%.3f f1=%.3f tp=%d fp=%d tn=%d fn=%d%n",
                name, m.accuracy(), m.precision(), m.recall(), m.f1(), m.truePositive(), m.falsePositive(),
                m.trueNegative(), m.falseNegative());
    }
}
