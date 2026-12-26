package bg.rentgo.notifications;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "rentgo.notifications.scheduled", matchIfMissing = true)
@RequiredArgsConstructor
public class DeadlineScheduler {

    private final NotificationService notifications;

    // Проверява скоро след стартиране и после на всеки час.
    @Scheduled(initialDelayString = "PT10S", fixedRateString = "PT1H")
    void check() {
        notifications.checkDeadlines();
    }
}
