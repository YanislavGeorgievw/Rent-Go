package bg.rentgo.reports;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import bg.rentgo.rentals.RentalTestBase;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class ReportTest extends RentalTestBase {

    private long family;
    private long city;
    private long client;

    @BeforeEach
    void prepare() throws Exception {
        rate(operatorA, "FAMILY", 50, 0.20);
        rate(operatorA, "CITY", 30, 0.10);
        family = car(operatorA, "B1111AA", "FAMILY");
        city = car(operatorA, "B2222AA", "CITY");
        client = client(operatorA, "AA11111");
    }

    // Заявка за период, зададен в дни спрямо днес.
    private ResultActions report(String name, int from, int to, String more) throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Sofia"));
        return get(operatorA, "/api/reports/" + name + "?from=" + today.plusDays(from) + "&to=" + today.plusDays(to)
                + more).andExpect(status().isOk());
    }

    // Връща автомобил и премества целия наем в миналото.
    private void finished(long car, int startDays, int endDays, int km, double cost) throws Exception {
        long id = issue(operatorA, car, client);
        int endKm = 1000 + km;
        jdbc.sql("update rental set start_km = 1000 where id = ?").param(id).update();
        if (cost > 0) {
            giveBackDamaged(operatorA, id, endKm, 3, cost).andExpect(status().isOk());
        } else {
            giveBack(operatorA, id, endKm, 5).andExpect(status().isOk());
        }
        jdbc.sql("update rental set start_at = now() - make_interval(days => ?), planned_end = now() - "
                        + "make_interval(days => ?), actual_end = now() - make_interval(days => ?) where id = ?")
                .params(startDays, endDays, endDays, id).update();
        jdbc.sql("update car set mileage = 1000 where id = ?").param(car).update();
    }

    @Test
    void availabilityUsesOverlapAndOverdueCarsAreTaken() throws Exception {
        finished(family, 20, 10, 100, 0);
        report("available-cars", -30, -21, "").andExpect(jsonPath("$.length()").value(2));
        report("available-cars", -15, -12, "").andExpect(jsonPath("$.length()").value(1));
        report("available-cars", -25, -15, "").andExpect(jsonPath("$.length()").value(1));
        report("available-cars", -12, -5, "").andExpect(jsonPath("$.length()").value(1));
        report("available-cars", -9, 0, "").andExpect(jsonPath("$.length()").value(2));
        long active = issue(operatorA, city, client);
        report("available-cars", 5, 6, "").andExpect(jsonPath("$.length()").value(2));
        moveBack(active, 72, 24);
        report("available-cars", 5, 6, "").andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void historyIncludesRentalsCrossingThePeriod() throws Exception {
        finished(family, 20, 10, 100, 0);
        report("rental-history", -12, -11, "").andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].kilometres").value(100));
        report("rental-history", -9, 0, "").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void totalsMatchManualCalculation() throws Exception {
        // Семеен: 50 + 100×0,20 + 30 = 100. Градски: 30 + 200×0,10 = 50 и 30 + 0 = 30.
        finished(family, 5, 4, 100, 30);
        finished(city, 5, 4, 200, 0);
        finished(city, 3, 2, 0, 0);
        report("operators", -10, 0, "").andExpect(jsonPath("$[0].issued").value(3))
                .andExpect(jsonPath("$[0].returned").value(3)).andExpect(jsonPath("$[0].revenue").value(180.0));
        report("operators", -3, 0, "").andExpect(jsonPath("$[0].returned").value(1))
                .andExpect(jsonPath("$[0].revenue").value(30.0));
        report("client-ratings", -10, 0, "").andExpect(jsonPath("$[0].averageScore").value(4.33))
                .andExpect(jsonPath("$[0].damages").value(1)).andExpect(jsonPath("$[0].returned").value(3));
        report("statistics", -10, 0, "").andExpect(jsonPath("$.models.length()").value(2))
                .andExpect(jsonPath("$.models[0].revenue").value(100.0)).andExpect(jsonPath("$.days.length()").value(2));
        report("statistics", -10, 0, "&carClass=CITY&search=skoda&smoker=false&category=ESTATE")
                .andExpect(jsonPath("$.models[0].rentals").value(2))
                .andExpect(jsonPath("$.models[0].kilometres").value(200))
                .andExpect(jsonPath("$.models[0].revenue").value(80.0));
        report("statistics", -10, 0, "&smoker=true").andExpect(jsonPath("$.models.length()").value(0));
    }

    @Test
    void emptyAndInvalidPeriods() throws Exception {
        report("client-ratings", -10, 0, "").andExpect(jsonPath("$.length()").value(0));
        get(operatorA, "/api/reports/statistics?from=2026-02-01&to=2026-01-01").andExpect(status().isBadRequest());
        get(operatorA, "/api/reports/statistics").andExpect(status().isBadRequest());
    }

    @Test
    void otherCompanySeesNothing() throws Exception {
        finished(family, 5, 4, 100, 0);
        LocalDate today = LocalDate.now();
        String period = "?from=" + today.minusDays(30) + "&to=" + today;
        for (String name : new String[]{"available-cars", "rental-history", "client-ratings"}) {
            get(operatorB, "/api/reports/" + name + period).andExpect(jsonPath("$.length()").value(0));
        }
        get(operatorB, "/api/reports/operators" + period).andExpect(jsonPath("$[0].issued").value(0));
        get(operatorB, "/api/reports/statistics" + period).andExpect(jsonPath("$.models.length()").value(0));
    }
}
