package bg.rentgo.cars;

import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import jakarta.validation.constraints.*;

public record CarRequest(
        @NotBlank(message = "Въведете регистрационен номер.") @Size(max = 14, message = "Твърде дълъг номер.")
        String plate,
        @NotBlank(message = "Въведете марка.") @Size(max = 50, message = "Най-много 50 знака.") String brand,
        @NotBlank(message = "Въведете модел.") @Size(max = 50, message = "Най-много 50 знака.") String model,
        @NotNull(message = "Въведете година.") @Min(value = 1980, message = "Годината е твърде стара.") Integer year,
        @NotNull(message = "Изберете клас.") CarClass carClass,
        @NotNull(message = "Изберете категория.") CarCategory category,
        @NotNull(message = "Изберете гориво.") Fuel fuel,
        @NotNull(message = "Изберете скоростна кутия.") Transmission transmission,
        @NotNull(message = "Въведете места.") @Min(value = 2, message = "Поне 2 места.")
        @Max(value = 9, message = "Най-много 9 места.") Integer seats,
        @NotNull(message = "Изберете цвят.")
        @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "Невалиден цвят.") String color,
        boolean smoker,
        @NotNull(message = "Въведете пробег.") @Min(value = 0, message = "Пробегът не може да е отрицателен.")
        @Max(value = 2_000_000, message = "Пробегът е твърде голям.") Integer mileage) {
}
