package bg.rentgo.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import bg.rentgo.ai.damage.DamageDetector;
import bg.rentgo.ai.recommendation.CarNeeds;
import bg.rentgo.ai.recommendation.ModelInterpreter;
import bg.rentgo.common.CarClass;
import bg.rentgo.rentals.RentalTestBase;
import bg.rentgo.users.AppUserPrincipal;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.JsonNode;

/** Проверява препоръката и анализа на снимки с подменени модели. */
class AiIntegrationTest extends RentalTestBase {

    @MockitoBean private ModelInterpreter model;
    @MockitoBean private DamageDetector detector;
    private long family;
    private long client;

    @BeforeEach
    void prepare() throws Exception {
        rate(operatorA, "FAMILY", 50, 0.20);
        family = car(operatorA, "B1111AA", "FAMILY");
        client = client(operatorA, "AA11111");
    }

    private JsonNode find(Map<String, Object> needs) throws Exception {
        return read(post(operatorA, "/api/ai/car-recommendations", Map.of("needs", needs, "until",
                Instant.now().plus(2, ChronoUnit.DAYS))).andExpect(status().isOk()));
    }

    @Test
    void modelIsUsedAndKeywordsReplaceItWhenItFails() throws Exception {
        when(model.isEnabled()).thenReturn(true);
        when(model.interpret(any())).thenReturn(new CarNeeds(CarClass.LUXURY, null, null, null, null, null, null))
                .thenThrow(new IllegalStateException("няма връзка"));
        var text = Map.of("text", "семейна кола");
        post(operatorA, "/api/ai/car-recommendations/interpret", text)
                .andExpect(jsonPath("$.source").value("MODEL")).andExpect(jsonPath("$.needs.carClass").value("LUXURY"));
        post(operatorA, "/api/ai/car-recommendations/interpret", text)
                .andExpect(jsonPath("$.source").value("KEYWORDS"))
                .andExpect(jsonPath("$.needs.carClass").value("FAMILY"));
    }

    @Test
    void onlyFreePricedOwnCarsAreSuggested() throws Exception {
        car(operatorA, "B2222AA", "LUXURY");
        rate(operatorB, "FAMILY", 10, 0);
        car(operatorB, "B3333AA", "FAMILY");
        var found = find(Map.of());
        assertThat(found.size()).isEqualTo(1);
        assertThat(found.get(0).get("car").get("id").asLong()).isEqualTo(family);
        assertThat(find(Map.of("carClass", "FAMILY", "minSeats", 5, "smoker", false)).size()).isEqualTo(1);
        assertThat(find(Map.of("maxPricePerDay", 49)).size()).isZero();
        assertThat(find(Map.of("minSeats", 7)).size()).isZero();
        issue(operatorA, family, client);
        assertThat(find(Map.of()).size()).isZero();
    }

    private void upload(long rental) throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "png", out);
        mvc.perform(multipart("/api/ai/rentals/" + rental + "/photos")
                .file(new MockMultipartFile("file", "a.png", "image/png", out.toByteArray())).with(csrf())
                .with(user(new AppUserPrincipal(operatorA.getId(), "x", "", operatorA.getRole(), true))))
                .andExpect(status().isCreated());
    }

    // Изчаква фоновия анализ да приключи.
    private JsonNode photos(long rental) throws Exception {
        for (int i = 0; i < 50; i++) {
            JsonNode photos = read(get(operatorA, "/api/ai/rentals/" + rental + "/photos")).get("photos");
            if (!photos.get(0).get("status").asString().equals("PENDING")) {
                return photos;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Анализът не приключи");
    }

    @Test
    void suggestionsNeverChangeThePriceByThemselves() throws Exception {
        when(detector.isEnabled()).thenReturn(true);
        when(detector.detect(any())).thenReturn(List.of(new DamageDetector.Finding("Врата", "Драскотина")));
        long rental = issue(operatorA, family, client);
        upload(rental);
        JsonNode suggestion = photos(rental).get(0).get("suggestions").get(0);
        String url = "/api/ai/damage-suggestions/" + suggestion.get("id").asLong() + "/decision";
        post(operatorB, url, Map.of("confirmed", true)).andExpect(status().isNotFound());
        post(operatorA, url, Map.of("confirmed", false)).andExpect(status().isNoContent());
        assertThat(photos(rental).get(0).get("suggestions").get(0).get("status").asString()).isEqualTo("REJECTED");
        get(operatorB, "/api/ai/rentals/" + rental + "/photos").andExpect(status().isNotFound());
        giveBack(operatorA, rental, 1000, 5).andExpect(jsonPath("$.summary.totalPrice").value(50.0));
    }

    @Test
    void returnWorksWhenTheModelFails() throws Exception {
        when(detector.isEnabled()).thenReturn(true);
        when(detector.detect(any())).thenThrow(new IllegalStateException("моделът спря"));
        long rental = issue(operatorA, family, client);
        upload(rental);
        assertThat(photos(rental).get(0).get("status").asString()).isEqualTo("FAILED");
        giveBack(operatorA, rental, 1000, 5).andExpect(status().isOk());
    }

    @Test
    void withoutModelPhotosAreOnlyStored() throws Exception {
        long rental = issue(operatorA, family, client);
        upload(rental);
        JsonNode photo = photos(rental).get(0);
        assertThat(photo.get("status").asString()).isEqualTo("DONE");
        assertThat(photo.get("suggestions").size()).isZero();
    }
}
