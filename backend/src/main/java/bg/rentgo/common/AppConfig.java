package bg.rentgo.common;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    // Общ часовник, който може да се подмени в тестовете.
    @Bean
    Clock clock(@Value("${rentgo.zone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
