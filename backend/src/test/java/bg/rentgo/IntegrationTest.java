package bg.rentgo;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import bg.rentgo.companies.Company;
import bg.rentgo.companies.CompanyRepository;
import bg.rentgo.users.*;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Обща основа: изчистена тестова база с две фирми и по един оператор. */
@SpringBootTest
@ActiveProfiles("test")
public abstract class IntegrationTest {

    protected static final String PASSWORD = "operator-password";
    // Хешира се само веднъж, защото BCrypt е бавен нарочно.
    private static final String HASH = new BCryptPasswordEncoder().encode(PASSWORD);

    @Autowired protected WebApplicationContext context;
    @Autowired protected JdbcClient jdbc;
    @Autowired protected JsonMapper json;
    @Autowired protected CompanyRepository companies;
    @Autowired protected UserRepository users;

    protected MockMvc mvc;
    protected Company companyA;
    protected Company companyB;
    protected AppUser operatorA;
    protected AppUser operatorB;
    protected AppUser admin;

    // Изчиства всички таблици без историята на миграциите.
    @BeforeEach
    void prepareDatabase() {
        String db = jdbc.sql("select current_database()").query(String.class).single();
        if (!db.equals("car_rental_test")) {
            throw new IllegalStateException("Тестовете работят само с car_rental_test, а не с " + db);
        }
        String tables = String.join(", ", jdbc.sql("select tablename from pg_tables where schemaname = current_schema() "
                + "and tablename <> 'flyway_schema_history'").query(String.class).list());
        jdbc.sql("truncate " + tables + " restart identity cascade").update();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        companyA = company("Фирма А", "111111111");
        companyB = company("Фирма Б", "222222222");
        operatorA = account("operator.a", Role.OPERATOR, companyA);
        operatorB = account("operator.b", Role.OPERATOR, companyB);
        admin = account("boss", Role.ADMIN, null);
    }

    protected Company company(String name, String number) {
        Company c = new Company();
        c.setName(name);
        c.setRegistrationNumber(number);
        c.setAddress("Варна");
        c.setPhone("0888000000");
        return companies.save(c);
    }

    protected AppUser account(String username, Role role, Company company) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setPasswordHash(HASH);
        u.setFullName(username);
        u.setRole(role);
        u.setCompany(company);
        return users.save(u);
    }

    // Изпраща заявка от името на даден потребител.
    protected ResultActions call(AppUser as, HttpMethod method, String url, Object body) throws Exception {
        var request = MockMvcRequestBuilders.request(method, url).with(csrf());
        if (as != null) {
            request.with(user(new AppUserPrincipal(as.getId(), as.getUsername(), "", as.getRole(), true)));
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request);
    }

    protected ResultActions get(AppUser as, String url) throws Exception {
        return call(as, HttpMethod.GET, url, null);
    }

    protected ResultActions post(AppUser as, String url, Object body) throws Exception {
        return call(as, HttpMethod.POST, url, body);
    }

    protected ResultActions put(AppUser as, String url, Object body) throws Exception {
        return call(as, HttpMethod.PUT, url, body);
    }

    protected ResultActions patch(AppUser as, String url, Object body) throws Exception {
        return call(as, HttpMethod.PATCH, url, body);
    }

    protected JsonNode read(ResultActions actions) throws Exception {
        return json.readTree(actions.andReturn().getResponse().getContentAsByteArray());
    }
}
