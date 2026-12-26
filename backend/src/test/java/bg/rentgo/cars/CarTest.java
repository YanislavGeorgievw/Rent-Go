package bg.rentgo.cars;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import bg.rentgo.IntegrationTest;
import bg.rentgo.users.AppUser;
import bg.rentgo.users.AppUserPrincipal;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class CarTest extends IntegrationTest {

    private Map<String, Object> body(String plate, String brand, String carClass, String category, boolean smoker) {
        Map<String, Object> m = new HashMap<>(Map.of("plate", plate, "brand", brand, "model", "Модел", "year", 2022,
                "carClass", carClass, "category", category, "fuel", "DIESEL", "transmission", "MANUAL", "seats", 5,
                "color", "#aabbcc"));
        m.put("smoker", smoker);
        m.put("mileage", 1000);
        return m;
    }

    private ResultActions upload(AppUser as, long carId, String name, byte[] content) throws Exception {
        return mvc.perform(multipart("/api/cars/" + carId + "/photos")
                .file(new MockMultipartFile("file", name, "image/jpeg", content)).with(csrf())
                .with(user(new AppUserPrincipal(as.getId(), "x", "", as.getRole(), true))));
    }

    @Test
    void filtersWorkAloneAndCombined() throws Exception {
        post(operatorA, "/api/cars", body("B1111AA", "Skoda", "FAMILY", "ESTATE", false))
                .andExpect(status().isCreated());
        post(operatorA, "/api/cars", body("B2222AA", "Audi", "LUXURY", "SEDAN", true));
        post(operatorA, "/api/cars", body("B3333AA", "Audi", "FAMILY", "SUV", false));
        Map<String, Integer> expected = Map.of("", 3, "carClass=FAMILY", 2, "smoker=true", 1, "search=audi", 2,
                "search=audi мод", 2, "search=в 1111", 1, "carClass=FAMILY&search=audi", 1, "minSeats=6", 0);
        for (var e : expected.entrySet()) {
            get(operatorA, "/api/cars?" + e.getKey()).andExpect(jsonPath("$.length()").value(e.getValue()));
        }
        get(operatorB, "/api/cars").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void duplicatePlateIsRefusedEvenInCyrillic() throws Exception {
        post(operatorA, "/api/cars", body("B1111AK", "A", "CITY", "SEDAN", false)).andExpect(status().isCreated());
        post(operatorA, "/api/cars", body("в 1111 ак", "B", "CITY", "SEDAN", false)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.fields.plate").exists());
    }

    @Test
    void photosAreCheckedStoredAndProtected() throws Exception {
        long id = read(post(operatorA, "/api/cars", body("B1111AA", "A", "CITY", "SEDAN", false))).get("id").asLong();
        upload(operatorA, id, "fake.jpg", "не е снимка".getBytes()).andExpect(status().isBadRequest());
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB), "png", out);
        upload(operatorB, id, "a.png", out.toByteArray()).andExpect(status().isNotFound());
        long photo = read(upload(operatorA, id, "../../evil.png", out.toByteArray())
                .andExpect(status().isCreated())).get("id").asLong();
        String url = "/api/cars/" + id + "/photos/" + photo;
        get(operatorA, url).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        get(operatorB, url).andExpect(status().isNotFound());
        String file = jdbc.sql("select file_name from car_photo").query(String.class).single();
        assertThat(Path.of("target/test-uploads", file)).exists();
        call(operatorA, HttpMethod.DELETE, url, null).andExpect(status().isNoContent());
        assertThat(Files.exists(Path.of("target/test-uploads", file))).isFalse();
    }

    @Test
    void ratesBelongToOneCompanyAndCannotBeNegative() throws Exception {
        put(operatorA, "/api/class-rates/CITY", Map.of("pricePerDay", 40, "pricePerKm", 0.15))
                .andExpect(status().isOk());
        put(operatorA, "/api/class-rates/CITY", Map.of("pricePerDay", -1, "pricePerKm", 0))
                .andExpect(status().isBadRequest());
        get(operatorA, "/api/class-rates").andExpect(jsonPath("$[0].pricePerDay").value(40));
        get(operatorB, "/api/class-rates").andExpect(jsonPath("$.length()").value(0));
    }
}
