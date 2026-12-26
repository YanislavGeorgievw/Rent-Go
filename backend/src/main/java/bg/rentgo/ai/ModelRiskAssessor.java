package bg.rentgo.ai;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Прогноза от обучения модел. Ако файлът липсва, системата продължава само с правилата. */
@Component
@Order(2)
public class ModelRiskAssessor implements RiskAssessor {

    private static final Logger log = LogManager.getLogger(ModelRiskAssessor.class);

    private final LogisticModel model;

    public ModelRiskAssessor(@Value("${rentgo.risk.model}") Resource file, JsonMapper json) {
        LogisticModel loaded = null;
        try (var input = file.getInputStream()) {
            loaded = json.readValue(input, LogisticModel.class);
        } catch (IOException | JacksonException e) {
            log.warn("Моделът за риск не е зареден, остават само правилата: {}", e.getMessage());
        }
        this.model = loaded;
    }

    // Под три приключени наема няма достатъчно данни за прогноза.
    @Override
    public Optional<Opinion> assess(ClientHistory h) {
        if (model == null || h.finished() < RiskFeatures.MIN_RENTALS) {
            return Optional.empty();
        }
        double[] x = RiskFeatures.of(h);
        double probability = model.predict(x);
        return Optional.of(new Opinion(probability >= model.threshold(), reasons(h, x), probability));
    }

    // Показва само показателите, които осезаемо повишават риска.
    private List<String> reasons(ClientHistory h, double[] x) {
        Locale bg = Locale.of("bg");
        String[] texts = {null, String.format(bg, "Средна оценка %.1f от 5", h.averageRating()),
                String.format(bg, "Закъснения при %.0f%% от наемите", h.lateShare() * 100),
                String.format(bg, "Щети при %.0f%% от наемите", h.damageShare() * 100),
                String.format(bg, "Средно закъснение %.0f часа", h.averageDelayHours())};
        List<String> reasons = new ArrayList<>();
        // Броят на наемите не е причина, която операторът може да използва.
        for (int j = 1; j < x.length; j++) {
            if (model.contribution(x, j) > 0.15) {
                reasons.add(texts[j]);
            }
        }
        return reasons;
    }
}
