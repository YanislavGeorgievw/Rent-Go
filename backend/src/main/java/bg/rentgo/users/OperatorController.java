package bg.rentgo.users;

import bg.rentgo.common.ActiveRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/operators")
@RequiredArgsConstructor
public class OperatorController {

    private final OperatorService service;

    public record PasswordRequest(@NotNull(message = "Въведете парола.")
                                  @Size(min = 8, max = 64, message = "Паролата е от 8 до 64 знака.") String password) {
    }

    @GetMapping
    public List<UserResponse> list() {
        return service.list();
    }

    public record CreateOperatorRequest(
            @NotNull(message = "Въведете потребителско име.")
            @Pattern(regexp = "[A-Za-z0-9._-]{3,50}",
                    message = "От 3 до 50 латински букви, цифри, точка или тире.") String username,
            @NotBlank(message = "Въведете име.")
            @Size(max = 120, message = "Най-много 120 знака.") String fullName,
            @NotNull(message = "Изберете фирма.") Long companyId,
            @NotNull(message = "Въведете парола.")
            @Size(min = 8, max = 64, message = "Паролата е от 8 до 64 знака.") String password) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateOperatorRequest r) {
        return service.create(new OperatorRequest(r.username(), r.fullName(), r.companyId()), r.password());
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody OperatorRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/active")
    public UserResponse setActive(@PathVariable Long id, @RequestBody ActiveRequest request) {
        return service.setActive(id, request.active());
    }

    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody PasswordRequest request) {
        service.resetPassword(id, request.password());
    }
}
