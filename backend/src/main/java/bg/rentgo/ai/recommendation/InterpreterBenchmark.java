package bg.rentgo.ai.recommendation;

import static bg.rentgo.common.CarCategory.*;
import static bg.rentgo.common.CarClass.*;

import bg.rentgo.ai.OllamaClient;
import bg.rentgo.cars.Fuel;
import bg.rentgo.cars.Transmission;
import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import tools.jackson.databind.json.JsonMapper;

/** Сравнява ключовите думи с локални модели върху 20 заявки. Аргументите са имената на моделите. */
public final class InterpreterBenchmark {

    static final Map<String, CarNeeds> REQUESTS = new LinkedHashMap<>();

    static {
        add("семейна кола за 5 души, непушачи", FAMILY, null, false, null, null, 5, null);
        add("Трябва ми нещо малко за града, до 40 евро на ден", CITY, null, null, null, null, null, 40);
        add("Луксозен седан с автоматик за бизнес среща", LUXURY, SEDAN, null, null, Transmission.AUTOMATIC, null, null);
        add("Джип на дизел за планината", null, SUV, null, Fuel.DIESEL, null, null, null);
        add("Комби за семейство с две деца и куче", FAMILY, ESTATE, null, null, null, null, null);
        add("Клиентът пуши и иска хибрид", null, null, true, Fuel.HYBRID, null, null, null);
        add("Ще пътуваме седем човека до морето", null, null, null, null, null, 7, null);
        add("Електрическа кола, каквато и да е", null, null, null, Fuel.ELECTRIC, null, null, null);
        add("Ръчни скорости, бензин, не повече от 35 € на ден", null, null, null, Fuel.PETROL, Transmission.MANUAL, null, 35);
        add("Не пушим, търсим икономична кола за двама", CITY, null, false, null, null, 2, null);
        add("Представителна кола за сватба", LUXURY, null, null, null, null, null, null);
        add("Искам кола за утре", null, null, null, null, null, null, null);
        add("Голям джип за шестима, автоматични скорости", null, SUV, null, null, Transmission.AUTOMATIC, 6, null);
        add("Кола на газ, че да излезе по-евтино", null, null, null, Fuel.LPG, null, null, null);
        add("Без миризма на цигари, моля, пътувам с бебе", FAMILY, null, false, null, null, null, null);
        add("Жена ми не кара ръчни, значи автоматик", null, null, null, null, Transmission.AUTOMATIC, null, null);
        add("Четирима приятели с много багаж, искаме комби", null, ESTATE, null, null, null, 4, null);
        add("Най-доброто, което имате, цената няма значение", LUXURY, null, null, null, null, null, null);
        add("Седан, дизел, за непушачи, бюджет 60 евро дневно", null, SEDAN, false, Fuel.DIESEL, null, null, 60);
        add("Нещо пъргаво за паркиране в центъра", CITY, null, null, null, null, null, null);
    }

    private InterpreterBenchmark() {
    }

    private static void add(String text, CarClass carClass, CarCategory category, Boolean smoker, Fuel fuel,
            Transmission transmission, Integer seats, Integer price) {
        REQUESTS.put(text, new CarNeeds(carClass, category, smoker, fuel, transmission, seats,
                price == null ? null : BigDecimal.valueOf(price)));
    }

    public static void main(String[] models) {
        measure("keywords", new KeywordInterpreter());
        var client = new OllamaClient("http://localhost:11434", Duration.ofMinutes(5), JsonMapper.builder().build());
        for (String model : models) {
            measure(model, new ModelInterpreter(client, model));
        }
    }

    // Брои напълно верните заявки и верните отделни филтри.
    private static void measure(String name, NeedsInterpreter interpreter) {
        int exact = 0, fields = 0;
        List<Long> times = new ArrayList<>();
        for (var e : REQUESTS.entrySet()) {
            long start = System.nanoTime();
            CarNeeds actual = interpreter.interpret(e.getKey());
            times.add((System.nanoTime() - start) / 1_000_000);
            int correct = matches(e.getValue(), actual);
            fields += correct;
            exact += correct == 7 ? 1 : 0;
            if (correct < 7) {
                System.out.println("  грешка: " + e.getKey() + " -> " + actual);
            }
        }
        times.sort(null);
        System.out.printf(Locale.US, "%s: exact=%d/%d fields=%d/%d median=%dms max=%dms%n", name, exact,
                REQUESTS.size(), fields, REQUESTS.size() * 7, times.get(times.size() / 2), times.getLast());
    }

    private static int matches(CarNeeds a, CarNeeds b) {
        boolean price = a.maxPricePerDay() == null ? b.maxPricePerDay() == null
                : b.maxPricePerDay() != null && a.maxPricePerDay().compareTo(b.maxPricePerDay()) == 0;
        boolean[] same = {a.carClass() == b.carClass(), a.category() == b.category(),
                Objects.equals(a.smoker(), b.smoker()), a.fuel() == b.fuel(), a.transmission() == b.transmission(),
                Objects.equals(a.minSeats(), b.minSeats()), price};
        int count = 0;
        for (boolean s : same) {
            count += s ? 1 : 0;
        }
        return count;
    }
}
