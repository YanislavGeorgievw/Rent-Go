package bg.rentgo.users;

import bg.rentgo.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final Logger log = LogManager.getLogger(AuthController.class);

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contexts;
    private final CurrentUser currentUser;

    public record LoginRequest(@NotBlank(message = "Въведете потребителско име.") String username,
                               @NotBlank(message = "Въведете парола.") String password) {
    }

    // Проверява паролата и започва нова сесия. Причината за отказ не се издава.
    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest login, HttpServletRequest request,
            HttpServletResponse response) {
        try {
            var auth = authenticationManager.authenticate(UsernamePasswordAuthenticationToken
                    .unauthenticated(login.username().strip().toLowerCase(), login.password()));
            if (request.getSession(false) != null) {
                request.changeSessionId();
            }
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            contexts.saveContext(context, request, response);
        } catch (AuthenticationException e) {
            log.warn("Неуспешен опит за вход");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Грешно потребителско име или парола.", Map.of());
        }
        AppUser user = currentUser.get();
        log.info("Вход: потребител {}, роля {}", user.getId(), user.getRole());
        return UserResponse.from(user);
    }

    // Връща влезлия потребител.
    @GetMapping("/me")
    public UserResponse me() {
        return UserResponse.from(currentUser.get());
    }
}
