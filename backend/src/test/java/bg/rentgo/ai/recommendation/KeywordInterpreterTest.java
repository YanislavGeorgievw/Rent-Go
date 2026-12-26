package bg.rentgo.ai.recommendation;

import static org.assertj.core.api.Assertions.assertThat;

import bg.rentgo.cars.Fuel;
import bg.rentgo.cars.Transmission;
import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class KeywordInterpreterTest {

    private final KeywordInterpreter keywords = new KeywordInterpreter();
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void documentedRequest() {
        assertThat(keywords.interpret("семейна кола за 5 души, непушачи"))
                .isEqualTo(new CarNeeds(CarClass.FAMILY, null, false, null, null, 5, null));
    }

    @Test
    void severalRequirements() {
        var needs = keywords.interpret("Луксозен джип на дизел с автоматик за седмина, пушим, до 150 евро");
        assertThat(needs.carClass()).isEqualTo(CarClass.LUXURY);
        assertThat(needs.category()).isEqualTo(CarCategory.SUV);
        assertThat(needs.fuel()).isEqualTo(Fuel.DIESEL);
        assertThat(needs.transmission()).isEqualTo(Transmission.AUTOMATIC);
        assertThat(needs.minSeats()).isEqualTo(7);
        assertThat(needs.smoker()).isTrue();
        assertThat(needs.maxPricePerDay()).isEqualByComparingTo("150");
    }

    @Test
    void textWithoutRequirementsGivesNoFilters() {
        assertThat(keywords.interpret("Добър ден, искам автомобил за утре").isEmpty()).isTrue();
    }

    @Test
    void modelAnswerIsCheckedBeforeUse() {
        var good = ModelInterpreter.parse(json.readTree("""
                {"carClass":"FAMILY","category":"NONE","smoker":"NO","fuel":"NONE","transmission":"NONE",
                 "minSeats":5,"maxPricePerDay":0}"""));
        assertThat(good).isEqualTo(new CarNeeds(CarClass.FAMILY, null, false, null, null, 5, null));
        var bad = ModelInterpreter.parse(json.readTree("""
                {"carClass":"SPACESHIP","minSeats":500,"maxPricePerDay":-3,"car":"Ferrari"}"""));
        assertThat(bad.isEmpty()).isTrue();
        assertThat(ModelInterpreter.parse(json.readTree("{}")).isEmpty()).isTrue();
    }
}
