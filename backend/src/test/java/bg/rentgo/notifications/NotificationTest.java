package bg.rentgo.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import bg.rentgo.rentals.RentalTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class NotificationTest extends RentalTestBase {

    @Autowired private NotificationService service;
    private long car;
    private long client;

    @BeforeEach
    void prepare() throws Exception {
        rate(operatorA, "FAMILY", 50, 0.20);
        car = car(operatorA, "B1111AA", "FAMILY");
        client = client(operatorA, "AA11111");
    }

    private long count(String type) {
        return jdbc.sql("select count(*) from notification where type = ?").param(type).query(Long.class).single();
    }

    @Test
    void deadlinesCreateEachNotificationOnce() throws Exception {
        long id = issue(operatorA, car, client);
        service.checkDeadlines();
        assertThat(count("EXPIRING")).isZero();
        moveBack(id, 48, -23);
        service.checkDeadlines();
        service.checkDeadlines();
        assertThat(count("EXPIRING")).isEqualTo(1);
        moveBack(id, 48, 1);
        service.checkDeadlines();
        service.checkDeadlines();
        assertThat(count("EXPIRED")).isEqualTo(1);
    }

    @Test
    void returnedRentalCreatesNothing() throws Exception {
        long id = issue(operatorA, car, client);
        moveBack(id, 48, 0);
        giveBack(operatorA, id, 1100, 5);
        service.checkDeadlines();
        assertThat(count("EXPIRED") + count("EXPIRING")).isZero();
    }

    @Test
    void clientWhoBecomesRiskyIsReportedOnce() throws Exception {
        for (int i = 1; i <= 3; i++) {
            giveBackDamaged(operatorA, issue(operatorA, car, client), 1000 + i, 4, 10).andExpect(status().isOk());
            assertThat(count("RISKY_CLIENT")).isEqualTo(i < 2 ? 0 : 1);
        }
        get(operatorA, "/api/clients/" + client + "/risk").andExpect(jsonPath("$.risky").value(true))
                .andExpect(jsonPath("$.reasons[0]").value("3 връщания с щети"));
        get(operatorB, "/api/clients/" + client + "/risk").andExpect(status().isNotFound());
    }

    @Test
    void clientWhoImprovesCanBeReportedAgain() throws Exception {
        giveBack(operatorA, issue(operatorA, car, client), 1001, 2);
        assertThat(count("RISKY_CLIENT")).isEqualTo(1);
        giveBack(operatorA, issue(operatorA, car, client), 1002, 5);
        giveBack(operatorA, issue(operatorA, car, client), 1003, 1);
        giveBack(operatorA, issue(operatorA, car, client), 1004, 1);
        assertThat(count("RISKY_CLIENT")).isEqualTo(2);
    }

    @Test
    void notificationsBelongToOneCompany() throws Exception {
        giveBack(operatorA, issue(operatorA, car, client), 1001, 1);
        long id = read(get(operatorA, "/api/notifications")).get(0).get("id").asLong();
        get(operatorB, "/api/notifications").andExpect(jsonPath("$.length()").value(0));
        post(operatorB, "/api/notifications/" + id + "/read", null).andExpect(status().isNotFound());
        post(operatorB, "/api/notifications/read-all", null).andExpect(status().isNoContent());
        get(operatorA, "/api/notifications").andExpect(jsonPath("$[0].read").value(false));
        post(operatorA, "/api/notifications/" + id + "/read", null).andExpect(status().isNoContent());
        get(operatorA, "/api/notifications").andExpect(jsonPath("$[0].read").value(true));
    }
}
