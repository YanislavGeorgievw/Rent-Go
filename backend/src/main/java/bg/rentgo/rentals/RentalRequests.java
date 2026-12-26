package bg.rentgo.rentals;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Заявките за отдаване и връщане. */
public final class RentalRequests {

    private RentalRequests() {
    }

    public record DamageInput(
            @NotBlank(message = "Изберете част.") @Size(max = 60, message = "Най-много 60 знака.") String part,
            @NotBlank(message = "Опишете щетата.") @Size(max = 300, message = "Най-много 300 знака.")
            String description,
            @NotNull(message = "Въведете стойност.") @DecimalMin(value = "0", message = "Не може да е отрицателна.")
            @Digits(integer = 6, fraction = 2, message = "Най-много 2 знака след запетаята.") BigDecimal cost) {
    }

    public record ProtocolInput(
            @Min(value = 0, message = "От 0 до 100.") @Max(value = 100, message = "От 0 до 100.") int fuelLevel,
            @NotNull(message = "Липсват бележки.") @Size(max = 1000, message = "Най-много 1000 знака.") String notes,
            @NotNull(message = "Липсва списък с щети.") @Size(max = 30, message = "Най-много 30 щети.")
            List<@Valid DamageInput> damages) {
    }

    public record IssueRequest(
            @NotNull(message = "Изберете автомобил.") Long carId,
            @NotNull(message = "Изберете клиент.") Long clientId,
            @NotNull(message = "Въведете срок.") Instant plannedEnd,
            @NotNull(message = "Попълнете протокола.") @Valid ProtocolInput protocol) {
    }

    public record ReturnRequest(
            @NotNull(message = "Въведете краен пробег.") @Max(value = 2_000_000, message = "Пробегът е твърде голям.")
            Integer endKm,
            @NotNull(message = "Изберете състояние.") ReturnStatus status,
            @NotNull(message = "Оценете клиента.") @Min(value = 1, message = "От 1 до 5.")
            @Max(value = 5, message = "От 1 до 5.") Integer score,
            @Size(max = 500, message = "Най-много 500 знака.") String comment,
            @Valid ProtocolInput protocol) {
    }

    public record PreviewRequest(
            @NotNull(message = "Въведете краен пробег.") @Max(value = 2_000_000, message = "Пробегът е твърде голям.")
            Integer endKm,
            @NotNull(message = "Липсва стойност на щетите.")
            @DecimalMin(value = "0", message = "Не може да е отрицателна.") BigDecimal damages) {
    }
}
