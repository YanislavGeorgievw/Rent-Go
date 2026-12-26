package bg.rentgo.rentals;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RentalTest extends RentalTestBase {

    private long car;
    private long client;

    @BeforeEach
    void prepare() throws Exception {
        rate(operatorA, "FAMILY", 50, 0.20);
        car = car(operatorA, "B1111AA", "FAMILY");
        client = client(operatorA, "AA11111");
    }

    @Test
    void fullRentalMatchesTheDocumentedPrice() throws Exception {
        long id = issue(operatorA, car, client);
        rate(operatorA, "FAMILY", 999, 9);
        moveBack(id, 71, -1);
        post(operatorA, "/api/rentals/" + id + "/price-preview", Map.of("endKm", 1200, "damages", 80))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(270.0));
        giveBackDamaged(operatorA, id, 1200, 3, 80).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalPrice").value(270.0)).andExpect(jsonPath("$.days").value(3))
                .andExpect(jsonPath("$.protocols.length()").value(2)).andExpect(jsonPath("$.score").value(3));
        get(operatorA, "/api/cars/" + car).andExpect(jsonPath("$.mileage").value(1200));
        post(operatorA, "/api/rentals", issueBody(car, client)).andExpect(status().isCreated());
    }

    @Test
    void onlyOneOfManySimultaneousRequestsGetsTheCar() throws Exception {
        int threads = 8;
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(threads)) {
            List<Future<Integer>> results = java.util.stream.IntStream.range(0, threads).mapToObj(i ->
                    pool.submit(() -> {
                        start.await();
                        return post(operatorA, "/api/rentals", issueBody(car, client)).andReturn().getResponse()
                                .getStatus();
                    })).toList();
            start.countDown();
            int created = 0;
            for (var r : results) {
                assertThat(r.get()).isIn(201, 409);
                created += r.get() == 201 ? 1 : 0;
            }
            assertThat(created).isEqualTo(1);
        }
        assertThat(jdbc.sql("select count(*) from protocol").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void invalidProtocolLeavesNoRental() throws Exception {
        Map<String, Object> body = new HashMap<>(issueBody(car, client));
        body.put("protocol", Map.of("fuelLevel", 150, "notes", "", "damages", List.of()));
        post(operatorA, "/api/rentals", body).andExpect(status().isBadRequest());
        assertThat(jdbc.sql("select count(*) from rental").query(Long.class).single()).isZero();
    }

    @Test
    void impossibleRentalsAreRefused() throws Exception {
        Map<String, Object> past = new HashMap<>(issueBody(car, client));
        past.put("plannedEnd", Instant.now().minusSeconds(60));
        post(operatorA, "/api/rentals", past).andExpect(status().isBadRequest());
        long unpriced = car(operatorA, "B2222AA", "CITY");
        post(operatorA, "/api/rentals", issueBody(unpriced, client)).andExpect(status().isConflict());
        patch(operatorA, "/api/clients/" + client + "/active", Map.of("active", false));
        post(operatorA, "/api/rentals", issueBody(car, client)).andExpect(status().isConflict());
    }

    @Test
    void impossibleReturnsAreRefused() throws Exception {
        long id = issue(operatorA, car, client);
        giveBack(operatorA, id, 999, 5).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.endKm").exists());
        giveBack(operatorA, id, 1100, 6).andExpect(status().isBadRequest());
        post(operatorA, "/api/rentals/" + id + "/return", Map.of("endKm", 1100, "status", "PROBLEMS", "score", 2))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.protocol").exists());
        giveBack(operatorA, id, 1100, 5).andExpect(status().isOk());
        giveBack(operatorA, id, 1100, 5).andExpect(status().isConflict());
    }

    @Test
    void otherCompanyHasNoAccess() throws Exception {
        long id = issue(operatorA, car, client);
        get(operatorB, "/api/rentals/" + id).andExpect(status().isNotFound());
        giveBack(operatorB, id, 1100, 5).andExpect(status().isNotFound());
        get(operatorB, "/api/rentals").andExpect(jsonPath("$.length()").value(0));
        rate(operatorB, "FAMILY", 10, 0);
        long clientB = client(operatorB, "BB11111");
        post(operatorB, "/api/rentals", issueBody(car, clientB)).andExpect(status().isNotFound());
    }

    @Test
    void lateReturnIsMarkedOnlyAfterTheGracePeriod() throws Exception {
        long id = issue(operatorA, car, client);
        moveBack(id, 48, 5);
        get(operatorA, "/api/rentals/" + id).andExpect(jsonPath("$.summary.overdue").value(true));
        giveBack(operatorA, id, 1100, 4).andExpect(jsonPath("$.summary.late").value(true));
        long second = issue(operatorA, car, client);
        moveBack(second, 48, 0);
        giveBack(operatorA, second, 1200, 4).andExpect(jsonPath("$.summary.late").value(false));
    }
}
