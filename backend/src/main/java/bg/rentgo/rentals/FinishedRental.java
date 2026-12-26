package bg.rentgo.rentals;

import java.time.Duration;
import java.time.Instant;

/** Минало отдаване, използвано при оценката на риска. */
public record FinishedRental(Instant plannedEnd, Instant actualEnd, boolean late, ReturnStatus returnStatus,
                             int score) {

    public boolean damaged() {
        return returnStatus == ReturnStatus.PROBLEMS;
    }

    // Закъснение в часове или нула, ако няма закъснение.
    public double delayHours() {
        return late ? Duration.between(plannedEnd, actualEnd).toMinutes() / 60.0 : 0;
    }
}
