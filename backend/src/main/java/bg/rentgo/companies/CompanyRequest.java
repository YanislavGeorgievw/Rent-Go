package bg.rentgo.companies;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyRequest(
        @NotBlank(message = "Въведете име.") @Size(max = 120, message = "Най-много 120 знака.") String name,
        @NotNull(message = "Въведете ЕИК.")
        @Pattern(regexp = "\\d{9}|\\d{13}", message = "ЕИК съдържа 9 или 13 цифри.") String registrationNumber,
        @NotBlank(message = "Въведете адрес.") @Size(max = 200, message = "Най-много 200 знака.") String address,
        @NotNull(message = "Въведете телефон.")
        @Pattern(regexp = "[+\\d][\\d ()/-]{5,28}", message = "Невалиден телефон.") String phone) {
}
