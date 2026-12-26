package bg.rentgo.users;

import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LogManager.getLogger(AdminInitializer.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    @Value("${rentgo.admin.username}")
    private String username;
    @Value("${rentgo.admin.password}")
    private String password;

    // Създава първия администратор само ако още няма такъв.
    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (password.isBlank()) {
            log.warn("Няма администратор. Задайте ADMIN_PASSWORD и стартирайте отново.");
            return;
        }
        AppUser admin = new AppUser();
        admin.setUsername(username.toLowerCase());
        admin.setPasswordHash(encoder.encode(password));
        admin.setFullName("Администратор");
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Създаден е първият администратор");
    }
}
