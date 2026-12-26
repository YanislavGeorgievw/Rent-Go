package bg.rentgo.users;

import bg.rentgo.common.ApiException;
import bg.rentgo.companies.CompanyService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OperatorService {

    private final UserRepository users;
    private final CompanyService companies;
    private final PasswordEncoder encoder;

    // Връща всички оператори.
    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return users.findByRoleOrderByFullName(Role.OPERATOR).stream().map(UserResponse::from).toList();
    }

    // Създава оператор с първоначална парола.
    public UserResponse create(OperatorRequest request, String password) {
        AppUser user = new AppUser();
        user.setRole(Role.OPERATOR);
        user.setPasswordHash(encoder.encode(password));
        return save(user, request);
    }

    // Променя данните на оператор.
    public UserResponse update(Long id, OperatorRequest request) {
        return save(get(id), request);
    }

    // Активира или деактивира оператор.
    public UserResponse setActive(Long id, boolean active) {
        AppUser user = get(id);
        user.setActive(active);
        return UserResponse.from(user);
    }

    // Задава нова парола.
    public void resetPassword(Long id, String password) {
        get(id).setPasswordHash(encoder.encode(password));
    }

    // Намира само оператор, така че администратор не може да бъде променен оттук.
    private AppUser get(Long id) {
        return users.findWithCompanyById(id).filter(u -> u.getRole() == Role.OPERATOR)
                .orElseThrow(() -> ApiException.notFound("Операторът не е намерен."));
    }

    // Проверява за заето потребителско име и записва данните.
    private UserResponse save(AppUser user, OperatorRequest request) {
        String username = request.username().toLowerCase();
        users.findByUsername(username).filter(other -> !other.getId().equals(user.getId())).ifPresent(other -> {
            throw ApiException.conflict("username", "Потребителското име е заето.");
        });
        user.setUsername(username);
        user.setFullName(request.fullName().strip());
        user.setCompany(companies.get(request.companyId()));
        return UserResponse.from(users.save(user));
    }
}
