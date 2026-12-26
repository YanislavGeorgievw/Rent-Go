package bg.rentgo.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import bg.rentgo.IntegrationTest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class AuthTest extends IntegrationTest {

    private Map<String, String> login(String username, String password) {
        return Map.of("username", username, "password", password);
    }

    @Test
    void healthIsPublicAndEverythingElseNeedsLogin() throws Exception {
        get(null, "/api/health").andExpect(status().isOk());
        get(null, "/api/clients").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").exists());
    }

    @Test
    void loginStartsSessionThatIdentifiesTheUser() throws Exception {
        HttpSession session = post(null, "/api/auth/login", login("Operator.A", PASSWORD))
                .andExpect(status().isOk()).andExpect(jsonPath("$.companyName").value("Фирма А"))
                .andReturn().getRequest().getSession(false);
        mvc.perform(MockMvcRequestBuilders.get("/api/auth/me").session((MockHttpSession) session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("operator.a"));
    }

    @Test
    void wrongPasswordAndInactiveUserGetTheSameMessage() throws Exception {
        operatorB.setActive(false);
        users.save(operatorB);
        String wrong = read(post(null, "/api/auth/login", login("operator.a", "грешна"))
                .andExpect(status().isUnauthorized())).get("message").asString();
        String inactive = read(post(null, "/api/auth/login", login("operator.b", PASSWORD))
                .andExpect(status().isUnauthorized())).get("message").asString();
        assertThat(wrong).isEqualTo(inactive);
    }

    @Test
    void operatorOfInactiveCompanyIsStoppedEvenWithOpenSession() throws Exception {
        patch(admin, "/api/companies/" + companyA.getId() + "/active", Map.of("active", false))
                .andExpect(status().isOk());
        post(null, "/api/auth/login", login("operator.a", PASSWORD)).andExpect(status().isUnauthorized());
        get(operatorA, "/api/clients").andExpect(status().isUnauthorized());
    }

    @Test
    void rolesSeeOnlyTheirFunctions() throws Exception {
        get(operatorA, "/api/companies").andExpect(status().isForbidden());
        get(operatorA, "/api/operators").andExpect(status().isForbidden());
        get(admin, "/api/clients").andExpect(status().isForbidden());
        get(admin, "/api/companies").andExpect(status().isOk());
    }

    @Test
    void changingRequestWithoutCsrfTokenIsRefused() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType("application/json")
                .content(json.writeValueAsString(login("operator.a", PASSWORD)))).andExpect(status().isForbidden());
    }

    @Test
    void databaseRefusesOperatorWithoutCompany() {
        assertThatThrownBy(() -> account("lonely", Role.OPERATOR, null))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void databaseRefusesDuplicateUsername() {
        assertThatThrownBy(() -> account("operator.a", Role.OPERATOR, companyB))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
