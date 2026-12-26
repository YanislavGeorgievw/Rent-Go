package bg.rentgo.reports;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Редовете на петте справки. */
public final class ReportRows {

    private ReportRows() {
    }

    public record AvailableCar(Long id, String plate, String brand, String model, String carClass, String category,
                               boolean smoker, int seats, String color) {
    }

    public record HistoryRow(Long id, Long carId, String carName, String plate, Long clientId, String clientName,
                             Instant startAt, Instant plannedEnd, Instant actualEnd, String status,
                             String returnStatus, boolean late, Integer kilometres, BigDecimal totalPrice) {
    }

    public record OperatorRow(Long id, String fullName, boolean active, int issued, int returned,
                              BigDecimal revenue) {
    }

    public record ClientRow(Long id, String fullName, int returned, BigDecimal averageScore, int damages, int delays,
                            BigDecimal revenue) {
    }

    public record ModelRow(String brand, String model, String carClass, String category, int rentals, int days,
                           int kilometres, BigDecimal revenue) {
    }

    public record DayRow(LocalDate day, int rentals, BigDecimal revenue) {
    }

    public record Statistics(List<ModelRow> models, List<DayRow> days) {
    }
}
