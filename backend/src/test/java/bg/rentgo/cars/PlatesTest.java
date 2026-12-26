package bg.rentgo.cars;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PlatesTest {

    @Test
    void cyrillicAndLatinPlatesAreTheSame() {
        assertThat(Plates.normalize("в 1234 ак")).isEqualTo("B1234AK").isEqualTo(Plates.normalize("B1234-AK"));
    }
}
