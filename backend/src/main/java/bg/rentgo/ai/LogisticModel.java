package bg.rentgo.ai;

import java.util.Arrays;

/** Логистична регресия: коефициенти, мащабиране на входа и граница за рисков клиент. */
public record LogisticModel(double[] means, double[] scales, double[] weights, double bias, double threshold) {

    // Обучава модела с градиентно спускане и L2 регуларизация.
    public static LogisticModel train(double[][] x, boolean[] y, int epochs, double rate, double l2) {
        int n = x.length;
        int k = x[0].length;
        double[] means = new double[k];
        double[] scales = new double[k];
        for (int j = 0; j < k; j++) {
            int column = j;
            means[j] = Arrays.stream(x).mapToDouble(r -> r[column]).average().orElse(0);
            double variance = Arrays.stream(x).mapToDouble(r -> Math.pow(r[column] - means[column], 2)).average()
                    .orElse(0);
            scales[j] = variance > 0 ? Math.sqrt(variance) : 1;
        }
        double[] weights = new double[k];
        double bias = 0;
        for (int epoch = 0; epoch < epochs; epoch++) {
            double[] gradient = new double[k];
            double biasGradient = 0;
            for (int i = 0; i < n; i++) {
                double z = bias;
                for (int j = 0; j < k; j++) {
                    z += weights[j] * (x[i][j] - means[j]) / scales[j];
                }
                double error = sigmoid(z) - (y[i] ? 1 : 0);
                for (int j = 0; j < k; j++) {
                    gradient[j] += error * (x[i][j] - means[j]) / scales[j];
                }
                biasGradient += error;
            }
            for (int j = 0; j < k; j++) {
                weights[j] -= rate * (gradient[j] / n + l2 * weights[j]);
            }
            bias -= rate * biasGradient / n;
        }
        return new LogisticModel(means, scales, weights, bias, 0.5);
    }

    // Вероятност между 0 и 1.
    public double predict(double[] x) {
        double z = bias;
        for (int j = 0; j < x.length; j++) {
            z += contribution(x, j);
        }
        return sigmoid(z);
    }

    // Принос на един показател. Положителният принос повишава риска.
    public double contribution(double[] x, int j) {
        return weights[j] * (x[j] - means[j]) / scales[j];
    }

    public LogisticModel withThreshold(double value) {
        return new LogisticModel(means, scales, weights, bias, value);
    }

    private static double sigmoid(double z) {
        return 1 / (1 + Math.exp(-z));
    }
}
