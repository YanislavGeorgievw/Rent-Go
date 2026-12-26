package bg.rentgo.companies;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import bg.rentgo.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AdminTest extends IntegrationTest {

    private Map<String, Object> companyBody(String number) {
        return Map.of("name", "Нова", "registrationNumber", number, "address", "София", "phone", "+359 888 123 456");
    }

    @Test
    void adminCreatesCompanyAndOperatorWhoCanLogIn() throws Exception {
        long id = read(post(admin, "/api/companies", companyBody("333333333")).andExpect(status().isCreated()))
                .get("id").asLong();
        post(admin, "/api/operators", Map.of("username", "Ivan.P", "fullName", "Иван", "companyId", id,
                "password", "long-enough")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        post(null, "/api/auth/login", Map.of("username", "ivan.p", "password", "long-enough"))
                .andExpect(status().isOk());
    }

    @Test
    void duplicatesReturnConflictWithField() throws Exception {
        post(admin, "/api/companies", companyBody("111111111")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.fields.registrationNumber").exists());
        post(admin, "/api/operators", Map.of("username", "operator.a", "fullName", "Х", "companyId",
                companyA.getId(), "password", "long-enough")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.fields.username").exists());
    }

    @Test
    void invalidFieldsAreListed() throws Exception {
        post(admin, "/api/companies", Map.of("name", " ", "registrationNumber", "12"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.name").exists())
                .andExpect(jsonPath("$.fields.registrationNumber").exists())
                .andExpect(jsonPath("$.fields.phone").exists());
    }

    @Test
    void passwordResetWorksOnlyForOperators() throws Exception {
        put(admin, "/api/operators/" + operatorA.getId() + "/password", Map.of("password", "new-password"))
                .andExpect(status().isNoContent());
        post(null, "/api/auth/login", Map.of("username", "operator.a", "password", "new-password"))
                .andExpect(status().isOk());
        put(admin, "/api/operators/" + admin.getId() + "/password", Map.of("password", "new-password"))
                .andExpect(status().isNotFound());
    }
}
