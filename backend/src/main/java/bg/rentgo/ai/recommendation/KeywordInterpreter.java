package bg.rentgo.ai.recommendation;

import bg.rentgo.cars.Fuel;
import bg.rentgo.cars.Transmission;
import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Разпознаване по ключови думи. Работи винаги и служи за сравнение с езиковия модел. */
@Component
public class KeywordInterpreter implements NeedsInterpreter {

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final Pattern SEATS = Pattern.compile(
            "(\\d+|двама|трима|четирима|петима|шестима|седмина|седем|шест|пет|четири)\\s*(?:-?\\s*)?"
                    + "(?:души|човека|човек|места|местна|пътници|възрастни)", FLAGS);
    private static final Pattern PEOPLE = Pattern.compile(
            "(?<!\\p{L})(двама|трима|четирима|петима|шестима|седмина)(?!\\p{L})", FLAGS);
    private static final Pattern PRICE = Pattern.compile(
            "(?:до|под|максимум|най-много)\\s*(\\d+(?:[.,]\\d{1,2})?)\\s*(?:€|евро|eur)", FLAGS);
    private static final Map<String, Integer> NUMBERS = Map.ofEntries(Map.entry("двама", 2), Map.entry("трима", 3),
            Map.entry("четирима", 4), Map.entry("четири", 4), Map.entry("петима", 5), Map.entry("пет", 5),
            Map.entry("шестима", 6), Map.entry("шест", 6), Map.entry("седмина", 7), Map.entry("седем", 7));

    @Override
    public boolean isEnabled() {
        return true;
    }

    // Първото съвпадение за всеки показател определя филтъра.
    @Override
    public CarNeeds interpret(String text) {
        String t = text.toLowerCase();
        return new CarNeeds(
                first(t, CarClass.class, "LUXURY", "луксоз|лукс|представител|бизнес", "FAMILY", "семей|деца",
                        "CITY", "градск|за града|в града|малка|икономич|евтин"),
                first(t, CarCategory.class, "ESTATE", "комби", "SUV", "джип|suv|сув|4x4|4х4|офроуд", "SEDAN", "седан"),
                smoker(t),
                first(t, Fuel.class, "HYBRID", "хибрид", "ELECTRIC", "електрич|електромобил", "DIESEL", "дизел",
                        "PETROL", "бензин", "LPG", "на газ|газов|lpg|агу"),
                first(t, Transmission.class, "AUTOMATIC", "автоматик|автоматич|автомат(?!оби)", "MANUAL",
                        "ръчни|ръчна"),
                seats(t), price(t));
    }

    private static Boolean smoker(String t) {
        if (Pattern.compile("непуш|не пуш|без пуш|за непушачи").matcher(t).find()) {
            return false;
        }
        return t.contains("пуша") || t.contains("пуши") ? true : null;
    }

    private static Integer seats(String t) {
        for (Pattern pattern : new Pattern[]{SEATS, PEOPLE}) {
            Matcher m = pattern.matcher(t);
            if (m.find()) {
                String value = m.group(1);
                int seats = NUMBERS.containsKey(value) ? NUMBERS.get(value)
                        : value.length() < 3 ? Integer.parseInt(value) : 0;
                return seats >= 1 && seats <= 9 ? seats : null;
            }
        }
        return null;
    }

    private static BigDecimal price(String t) {
        Matcher m = PRICE.matcher(t);
        return m.find() ? new BigDecimal(m.group(1).replace(',', '.')) : null;
    }

    // Двойки от стойност и израз, който я разпознава.
    private static <E extends Enum<E>> E first(String text, Class<E> type, String... pairs) {
        Map<String, String> patterns = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            patterns.put(pairs[i], pairs[i + 1]);
        }
        for (var e : patterns.entrySet()) {
            if (Pattern.compile("(?<!\\p{L})(?:" + e.getValue() + ")").matcher(text).find()) {
                return Enum.valueOf(type, e.getKey());
            }
        }
        return null;
    }
}
