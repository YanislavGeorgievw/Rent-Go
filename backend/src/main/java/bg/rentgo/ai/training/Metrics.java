package bg.rentgo.ai.training;

import bg.rentgo.ai.training.SimulatedClients.Example;
import java.util.List;
import java.util.function.Predicate;

/** Резултати от проверка: матрица на грешките и производните показатели. */
public record Metrics(int truePositive, int falsePositive, int trueNegative, int falseNegative) {

    public static Metrics of(List<Example> examples, Predicate<Example> predictsProblem) {
        int tp = 0, fp = 0, tn = 0, fn = 0;
        for (Example e : examples) {
            boolean predicted = predictsProblem.test(e);
            if (predicted && e.nextProblem()) tp++;
            else if (predicted) fp++;
            else if (e.nextProblem()) fn++;
            else tn++;
        }
        return new Metrics(tp, fp, tn, fn);
    }

    public double accuracy() {
        return (double) (truePositive + trueNegative)
                / (truePositive + trueNegative + falsePositive + falseNegative);
    }

    public double precision() {
        return truePositive == 0 ? 0 : (double) truePositive / (truePositive + falsePositive);
    }

    public double recall() {
        return truePositive == 0 ? 0 : (double) truePositive / (truePositive + falseNegative);
    }

    public double f1() {
        return truePositive == 0 ? 0 : 2 * precision() * recall() / (precision() + recall());
    }
}
