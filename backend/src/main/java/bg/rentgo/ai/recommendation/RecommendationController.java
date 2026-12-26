package bg.rentgo.ai.recommendation;

import bg.rentgo.ai.recommendation.RecommendationService.Interpretation;
import bg.rentgo.ai.recommendation.RecommendationService.Suggestion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai/car-recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService service;

    public record TextRequest(@NotBlank(message = "Опишете какво търси клиентът.")
                              @Size(max = 500, message = "Най-много 500 знака.") String text) {
    }

    public record SearchRequest(@NotNull(message = "Липсват филтри.") CarNeeds needs,
                                @NotNull(message = "Изберете срок.") Instant until) {
    }

    // Първа стъпка: текстът се превръща във филтри.
    @PostMapping("/interpret")
    public Interpretation interpret(@Valid @RequestBody TextRequest request) {
        return service.interpret(request.text());
    }

    // Втора стъпка: филтрите, вече проверени от оператора, избират автомобилите.
    @PostMapping
    public List<Suggestion> find(@Valid @RequestBody SearchRequest request) {
        return service.find(request.needs(), request.until());
    }
}
