package bg.rentgo.users;

import bg.rentgo.common.ApiException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Дава влезлия потребител и неговата фирма на останалите модули. */
@Component
@RequiredArgsConstructor
public class CurrentUser {

    private final UserRepository users;

    // Зарежда потребителя от базата, за да спре веднага достъпът на деактивиран профил.
    public AppUser get() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserPrincipal principal) {
            return users.findWithCompanyById(principal.id()).filter(AppUser::canLogIn)
                    .orElseThrow(CurrentUser::loggedOut);
        }
        throw loggedOut();
    }

    // Фирмата винаги идва от влезлия потребител и никога от заявката.
    public Long companyId() {
        return get().getCompany().getId();
    }

    private static ApiException loggedOut() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Влезте в системата.", Map.of());
    }
}
