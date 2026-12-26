package bg.rentgo.clients;

import jakarta.validation.constraints.*;

public record ClientRequest(
        @NotBlank(message = "Въведете име.") @Size(max = 120, message = "Най-много 120 знака.") String fullName,
        @NotNull(message = "Въведете номер на книжка.")
        @Pattern(regexp = "[A-Za-zА-Яа-я0-9]{5,20}", message = "От 5 до 20 букви и цифри.") String licenceNumber,
        @NotNull(message = "Въведете телефон.")
        @Pattern(regexp = "[+\\d][\\d ()/-]{5,28}", message = "Невалиден телефон.") String phone,
        @Email(message = "Невалиден имейл.") @Size(max = 120, message = "Най-много 120 знака.") String email) {
}
