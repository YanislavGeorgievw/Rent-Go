package bg.rentgo.ai;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Връзка с локалния сървър Ollama. Данните не напускат компютъра. */
@Component
public class OllamaClient {

    private final RestClient http;
    private final JsonMapper json;

    public OllamaClient(@Value("${rentgo.ai.ollama-url}") String url, @Value("${rentgo.ai.timeout}") Duration timeout,
            JsonMapper json) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).version(HttpClient.Version.HTTP_1_1)
                        .build());
        factory.setReadTimeout(timeout);
        this.http = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.json = json;
    }

    // Изпраща въпрос и връща отговор, който следва зададената JSON схема.
    public JsonNode ask(String model, String instructions, String text, byte[] image, Map<String, Object> schema) {
        Map<String, Object> message = new HashMap<>(Map.of("role", "user", "content", text));
        if (image != null) {
            message.put("images", List.of(Base64.getEncoder().encodeToString(image)));
        }
        Map<String, Object> body = Map.of("model", model, "stream", false, "format", schema,
                "options", Map.of("temperature", 0),
                "messages", List.of(Map.of("role", "system", "content", instructions), message));
        JsonNode answer = http.post().uri("/api/chat").contentType(MediaType.APPLICATION_JSON).body(body).retrieve()
                .body(JsonNode.class);
        if (answer == null) {
            throw new IllegalStateException("Празен отговор от модела");
        }
        return json.readTree(answer.path("message").path("content").asString(""));
    }
}
