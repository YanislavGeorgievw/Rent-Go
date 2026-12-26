package bg.rentgo.ai.training;

import bg.rentgo.ai.ClientHistory;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Генерирани клиенти за обучение, защото реална история няма.
 * Всеки клиент има скрита надеждност от 0 до 1, която моделът не вижда. От нея зависи всеки негов наем.
 * Етикетът е изходът на следващия наем, а не правилата за рисков клиент.
 */
public final class SimulatedClients {

    /** Историята на клиента и дали следващият му наем е завършил със закъснение или щета. */
    public record Example(int client, ClientHistory history, boolean nextProblem) {
    }

    private record Outcome(boolean late, boolean damaged, double delayHours, int score) {
    }

    private SimulatedClients() {
    }

    // Еднакво начално число дава винаги едни и същи данни.
    public static List<Example> generate(int count, long seed) {
        Random random = new Random(seed);
        List<Example> examples = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            // Повечето клиенти са надеждни, малка част са проблемни.
            double unreliable = Math.pow(random.nextDouble(), 2.2);
            int past = 3 + random.nextInt(10);
            List<Outcome> outcomes = new ArrayList<>();
            for (int j = 0; j < past; j++) {
                outcomes.add(rent(unreliable, random));
            }
            Outcome next = rent(unreliable, random);
            examples.add(new Example(i, summarize(outcomes), next.late() || next.damaged()));
        }
        return examples;
    }

    // Един наем: шансът за закъснение и щета расте с ненадеждността.
    private static Outcome rent(double unreliable, Random random) {
        boolean late = random.nextDouble() < 0.04 + 0.62 * unreliable;
        boolean damaged = random.nextDouble() < 0.03 + 0.38 * unreliable;
        double delay = late ? 1 - Math.log(1 - random.nextDouble()) * (3 + 24 * unreliable) : 0;
        double score = 4.8 - (late ? 1.1 : 0) - (damaged ? 1.4 : 0) + random.nextGaussian() * 0.6;
        return new Outcome(late, damaged, delay, (int) Math.clamp(Math.round(score), 1, 5));
    }

    private static ClientHistory summarize(List<Outcome> outcomes) {
        return new ClientHistory(outcomes.size(),
                outcomes.stream().mapToInt(Outcome::score).average().orElse(0),
                (int) outcomes.stream().filter(Outcome::late).count(),
                (int) outcomes.stream().filter(Outcome::damaged).count(),
                outcomes.stream().mapToDouble(Outcome::delayHours).average().orElse(0));
    }
}
