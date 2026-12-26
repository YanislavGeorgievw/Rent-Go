package bg.rentgo.users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OperatorRequest(
        @NotNull(message = "Въведете потребителско име.")
        @Pattern(regexp = "[A-Za-z0-9._-]{3,50}", message = "От 3 до 50 латински букви, цифри, точка или тире.")
        String username,
        @NotBlank(message = "Въведете име.") @Size(max = 120, message = "Най-много 120 знака.") String fullName,
        @NotNull(message = "Изберете фирма.") Long companyId) {
}
