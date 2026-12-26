package bg.rentgo.clients;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import bg.rentgo.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClientTest extends IntegrationTest {

    private Map<String, String> body(String name, String licence) {
        return Map.of("fullName", name, "licenceNumber", licence, "phone", "0888 123 456", "email", "");
    }

    @Test
    void operatorFindsClientByNamePhoneAndLicence() throws Exception {
        post(operatorA, "/api/clients", body("Мария Иванова", "ab12345")).andExpect(status().isCreated());
        for (String text : new String[]{"мария", "0888 123", "888123456", "AB123"}) {
            get(operatorA, "/api/clients?search=" + text)
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        }
    }

    @Test
    void otherCompanyCannotSeeOrChangeClient() throws Exception {
        long id = read(post(operatorB, "/api/clients", body("Петър", "CD12345"))).get("id").asLong();
        get(operatorA, "/api/clients/" + id).andExpect(status().isNotFound());
        put(operatorA, "/api/clients/" + id, body("Крадец", "CD12345")).andExpect(status().isNotFound());
        patch(operatorA, "/api/clients/" + id + "/active", Map.of("active", false)).andExpect(status().isNotFound());
        get(operatorA, "/api/clients").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void licenceIsUniqueOnlyInsideCompany() throws Exception {
        post(operatorA, "/api/clients", body("Първи", "EF12345")).andExpect(status().isCreated());
        post(operatorA, "/api/clients", body("Втори", "ef12345")).andExpect(status().isConflict());
        post(operatorB, "/api/clients", body("Трети", "EF12345")).andExpect(status().isCreated());
    }
}
