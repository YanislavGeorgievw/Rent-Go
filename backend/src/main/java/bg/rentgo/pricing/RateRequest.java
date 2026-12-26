package bg.rentgo.pricing;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record RateRequest(
        @NotNull(message = "Въведете цена.") @DecimalMin(value = "0", message = "Цената не може да е отрицателна.")
        @Digits(integer = 6, fraction = 2, message = "Най-много 2 знака след запетаята.") BigDecimal pricePerDay,
        @NotNull(message = "Въведете цена.") @DecimalMin(value = "0", message = "Цената не може да е отрицателна.")
        @Digits(integer = 6, fraction = 2, message = "Най-много 2 знака след запетаята.") BigDecimal pricePerKm) {
}
