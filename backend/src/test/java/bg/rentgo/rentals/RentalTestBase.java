package bg.rentgo.rentals;

import bg.rentgo.IntegrationTest;
import bg.rentgo.users.AppUser;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.test.web.servlet.ResultActions;

/** Помощни методи за тестове, които работят с отдавания. */
public abstract class RentalTestBase extends IntegrationTest {

    protected long car(AppUser as, String plate, String carClass) throws Exception {
        Map<String, Object> m = new HashMap<>(Map.of("plate", plate, "brand", "Skoda", "model", "Octavia", "year",
                2022, "carClass", carClass, "category", "ESTATE", "fuel", "DIESEL", "transmission", "MANUAL",
                "seats", 5, "color", "#aabbcc"));
        m.put("mileage", 1000);
        m.put("smoker", false);
        return read(post(as, "/api/cars", m)).get("id").asLong();
    }

    protected long client(AppUser as, String licence) throws Exception {
        return read(post(as, "/api/clients", Map.of("fullName", "Клиент " + licence, "licenceNumber", licence,
                "phone", "0888123456"))).get("id").asLong();
    }

    protected void rate(AppUser as, String carClass, double day, double km) throws Exception {
        put(as, "/api/class-rates/" + carClass, Map.of("pricePerDay", day, "pricePerKm", km));
    }

    protected Map<String, Object> issueBody(long car, long client) {
        return Map.of("carId", car, "clientId", client, "plannedEnd", Instant.now().plus(3, ChronoUnit.DAYS),
                "protocol", Map.of("fuelLevel", 100, "notes", "Чист", "damages", List.of()));
    }

    protected long issue(AppUser as, long car, long client) throws Exception {
        return read(post(as, "/api/rentals", issueBody(car, client))).get("summary").get("id").asLong();
    }

    // Премества отдаване в миналото, за да се проверят дни и закъснения.
    protected void moveBack(long rental, int startHoursAgo, int plannedHoursAgo) {
        jdbc.sql("update rental set start_at = now() - make_interval(hours => ?), "
                        + "planned_end = now() - make_interval(hours => ?) where id = ?")
                .params(startHoursAgo, plannedHoursAgo, rental).update();
    }

    protected ResultActions giveBack(AppUser as, long rental, int endKm, int score) throws Exception {
        return post(as, "/api/rentals/" + rental + "/return", Map.of("endKm", endKm, "status", "OK", "score", score));
    }

    protected ResultActions giveBackDamaged(AppUser as, long rental, int endKm, int score, double cost)
            throws Exception {
        return post(as, "/api/rentals/" + rental + "/return", Map.of("endKm", endKm, "status", "PROBLEMS", "score",
                score, "protocol", Map.of("fuelLevel", 50, "notes", "", "damages",
                        List.of(Map.of("part", "Врата", "description", "Драскотина", "cost", cost)))));
    }
}
