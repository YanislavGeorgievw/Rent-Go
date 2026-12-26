package bg.rentgo.demo;

import bg.rentgo.cars.*;
import bg.rentgo.clients.Client;
import bg.rentgo.clients.ClientRepository;
import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import bg.rentgo.companies.Company;
import bg.rentgo.companies.CompanyRepository;
import bg.rentgo.notifications.NotificationService;
import bg.rentgo.pricing.*;
import bg.rentgo.rentals.*;
import bg.rentgo.users.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Примерни данни за показване на системата. Зареждат се само с профил demo и само в празна база. */
@Component
@Profile("demo")
@Order(2)
@RequiredArgsConstructor
public class DemoData implements ApplicationRunner {

    private static final Logger log = LogManager.getLogger(DemoData.class);

    private final CompanyRepository companies;
    private final UserRepository users;
    private final ClientRepository clients;
    private final CarRepository cars;
    private final ClassRateRepository rates;
    private final RentalRepository rentals;
    private final ProtocolRepository protocols;
    private final ClientRatingRepository ratings;
    private final NotificationService notifications;
    private final PasswordEncoder encoder;
    private final Clock clock;
    @Value("${DEMO_PASSWORD:}")
    private String password;

    /** Минало отдаване: индекси, преди колко дни е започнало, срок и реално времетраене в часове. */
    private record Past(int car, int client, int operator, int daysAgo, int plannedDays, int actualHours, int km,
                        int damages, int score) {
    }

    private static final List<Past> HISTORY = List.of(
            new Past(0, 0, 0, 88, 3, 70, 420, 0, 5), new Past(4, 1, 1, 86, 5, 118, 760, 0, 5),
            new Past(8, 2, 0, 84, 2, 46, 310, 0, 4), new Past(1, 3, 1, 80, 2, 75, 280, 180, 2),
            new Past(5, 4, 0, 78, 7, 166, 1240, 0, 5), new Past(9, 5, 1, 74, 3, 71, 540, 0, 4),
            new Past(2, 6, 0, 70, 1, 22, 90, 0, 5), new Past(6, 3, 1, 66, 3, 98, 610, 0, 2),
            new Past(10, 7, 0, 63, 4, 94, 880, 0, 5), new Past(0, 8, 1, 60, 2, 47, 210, 60, 3),
            new Past(3, 0, 0, 56, 5, 119, 690, 0, 5), new Past(7, 1, 1, 52, 3, 70, 450, 0, 5),
            new Past(4, 9, 0, 49, 2, 47, 330, 0, 4), new Past(8, 3, 1, 45, 2, 81, 390, 450, 1),
            new Past(1, 2, 0, 42, 3, 69, 270, 0, 5), new Past(5, 6, 1, 38, 4, 95, 720, 0, 4),
            new Past(2, 4, 0, 34, 2, 48, 160, 0, 5), new Past(9, 7, 1, 30, 5, 120, 1100, 0, 5),
            new Past(6, 8, 0, 27, 3, 76, 520, 0, 3), new Past(0, 5, 1, 24, 1, 23, 80, 0, 5),
            new Past(3, 9, 0, 20, 2, 46, 240, 0, 4), new Past(10, 0, 1, 17, 3, 72, 640, 0, 5),
            new Past(7, 2, 0, 13, 4, 94, 580, 120, 3), new Past(4, 4, 1, 10, 3, 71, 410, 0, 5),
            new Past(1, 6, 0, 7, 2, 45, 190, 0, 5), new Past(5, 1, 1, 5, 3, 70, 480, 0, 5));

    // Създава двете фирми с техните данни.
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (companies.count() > 0) {
            log.info("Базата не е празна, примерните данни се пропускат");
            return;
        }
        if (password.isBlank()) {
            throw new IllegalStateException("Задайте DEMO_PASSWORD за примерните оператори");
        }
        String hash = encoder.encode(password);
        Company sea = company("Морски бряг Рент", "203456789", "бул. „Приморски“ 14, Варна", "+359 52 600 100");
        List<AppUser> team = List.of(operator("maria", "Мария Стоянова", sea, hash),
                operator("georgi", "Георги Димов", sea, hash));
        rates(sea, "32.00", "0.12", "55.00", "0.18", "120.00", "0.35");
        List<Car> fleet = List.of(
                car(sea, "B1024KA", "Dacia", "Logan", 2021, CarClass.CITY, CarCategory.SEDAN, "#e8743b", Fuel.PETROL, false, false, 48200),
                car(sea, "B2210HT", "Toyota", "Yaris Cross", 2023, CarClass.CITY, CarCategory.SUV, "#c8261f", Fuel.HYBRID, true, false, 21400),
                car(sea, "B3377MC", "Hyundai", "i20", 2022, CarClass.CITY, CarCategory.SEDAN, "#f4f5f6", Fuel.PETROL, false, true, 35100),
                car(sea, "B4401PK", "Renault", "Captur", 2020, CarClass.CITY, CarCategory.SUV, "#ffc400", Fuel.LPG, false, true, 67300),
                car(sea, "B5512TX", "Skoda", "Octavia", 2022, CarClass.FAMILY, CarCategory.ESTATE, "#1746d1", Fuel.DIESEL, true, false, 54800),
                car(sea, "B6093BB", "Peugeot", "5008", 2023, CarClass.FAMILY, CarCategory.SUV, "#0f7a55", Fuel.DIESEL, true, false, 30900),
                car(sea, "B7718KM", "Volkswagen", "Passat", 2021, CarClass.FAMILY, CarCategory.ESTATE, "#b9c0c9", Fuel.DIESEL, false, true, 82600),
                car(sea, "B8125EH", "Toyota", "Corolla", 2024, CarClass.FAMILY, CarCategory.SEDAN, "#f4f5f6", Fuel.HYBRID, true, false, 12700),
                car(sea, "B9000AB", "BMW", "530e", 2023, CarClass.LUXURY, CarCategory.SEDAN, "#14181f", Fuel.HYBRID, true, false, 26500),
                car(sea, "B9191OO", "Volvo", "XC90", 2024, CarClass.LUXURY, CarCategory.SUV, "#4a5260", Fuel.HYBRID, true, false, 18300),
                car(sea, "B9977PP", "Audi", "A6 Avant", 2022, CarClass.LUXURY, CarCategory.ESTATE, "#7a4a2b", Fuel.DIESEL, true, true, 41900),
                car(sea, "B1188XC", "Tesla", "Model 3", 2024, CarClass.LUXURY, CarCategory.SEDAN, "#c8261f", Fuel.ELECTRIC, true, false, 9800));
        List<Client> people = clients(sea, "Иван Петров", "Елена Колева", "Николай Тодоров", "Стефан Маринов",
                "Десислава Иванова", "Петър Ангелов", "Ралица Георгиева", "Димитър Василев", "Калоян Илиев",
                "Виктория Попова");
        HISTORY.forEach(p -> past(fleet.get(p.car()), people.get(p.client()), team.get(p.operator()), p));
        people.forEach(client -> notifications.checkRisk(client.getId(), null));

        Instant now = clock.instant();
        active(fleet.get(3), people.get(8), team.get(0), now.minus(Duration.ofHours(77)), now.minus(Duration.ofHours(5)));
        active(fleet.get(6), people.get(0), team.get(1), now.minus(Duration.ofHours(40)), now.plus(Duration.ofHours(8)));
        active(fleet.get(9), people.get(7), team.get(0), now.minus(Duration.ofHours(20)), now.plus(Duration.ofHours(76)));
        active(fleet.get(2), people.get(5), team.get(1), now.minus(Duration.ofHours(3)), now.plus(Duration.ofHours(117)));

        Company city = company("Сити Мобил", "205987654", "ул. „Оборище“ 22, София", "+359 2 900 200");
        AppUser elena = operator("elena", "Елена Русева", city, hash);
        rates(city, "36.00", "0.14", "60.00", "0.20", "140.00", "0.40");
        Car fabia = car(city, "CB1020KT", "Skoda", "Fabia", 2022, CarClass.CITY, CarCategory.ESTATE, "#1746d1", Fuel.PETROL, false, false, 39000);
        car(city, "CB3344PA", "Kia", "Sportage", 2023, CarClass.FAMILY, CarCategory.SUV, "#e8743b", Fuel.DIESEL, true, false, 22000);
        List<Client> cityPeople = clients(city, "Боян Христов", "Ивет Савова");
        past(fabia, cityPeople.get(0), elena, new Past(0, 0, 0, 12, 2, 44, 230, 0, 5));
        log.info("Заредени са примерните данни");
    }

    private Company company(String name, String number, String address, String phone) {
        Company c = new Company();
        c.setName(name);
        c.setRegistrationNumber(number);
        c.setAddress(address);
        c.setPhone(phone);
        return companies.save(c);
    }

    private AppUser operator(String username, String name, Company company, String hash) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setFullName(name);
        u.setPasswordHash(hash);
        u.setRole(Role.OPERATOR);
        u.setCompany(company);
        return users.save(u);
    }

    // Цените са по двойки: на ден и на километър за градски, семеен и луксозен клас.
    private void rates(Company company, String... prices) {
        CarClass[] classes = {CarClass.CITY, CarClass.FAMILY, CarClass.LUXURY};
        for (int i = 0; i < classes.length; i++) {
            ClassRate rate = new ClassRate();
            rate.setCompany(company);
            rate.setCarClass(classes[i]);
            rate.setPricePerDay(new BigDecimal(prices[2 * i]));
            rate.setPricePerKm(new BigDecimal(prices[2 * i + 1]));
            rates.save(rate);
        }
    }

    private Car car(Company company, String plate, String brand, String model, int year, CarClass carClass,
            CarCategory category, String color, Fuel fuel, boolean automatic, boolean smoker, int mileage) {
        Car c = new Car();
        c.setCompany(company);
        c.setPlate(plate);
        c.setBrand(brand);
        c.setModel(model);
        c.setYear(year);
        c.setCarClass(carClass);
        c.setCategory(category);
        c.setColor(color);
        c.setFuel(fuel);
        c.setTransmission(automatic ? Transmission.AUTOMATIC : Transmission.MANUAL);
        c.setSeats(model.equals("5008") || model.equals("XC90") ? 7 : 5);
        c.setSmoker(smoker);
        c.setMileage(mileage);
        return cars.save(c);
    }

    // Измислени клиенти с поредни номера на книжки и телефони.
    private List<Client> clients(Company company, String... names) {
        List<Client> result = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            Client c = new Client();
            c.setCompany(company);
            c.setFullName(names[i]);
            c.setLicenceNumber("28" + (1000000 + company.getId() * 100000 + i * 137));
            c.setPhone("+359 88 000 0" + (100 + i));
            c.setCreatedAt(clock.instant().minus(Duration.ofDays(120 - i)));
            result.add(clients.save(c));
        }
        return result;
    }

    // Записва приключено отдаване със същото изчисление, което използва и системата.
    private void past(Car car, Client client, AppUser operator, Past p) {
        Instant start = clock.instant().minus(Duration.ofDays(p.daysAgo()));
        Instant end = start.plus(Duration.ofHours(p.actualHours()));
        Rental rental = rental(car, client, operator, start, start.plus(Duration.ofDays(p.plannedDays())));
        var price = PriceCalculator.calculate(start, end, p.km(), rental.getDayRate(), rental.getKmRate(),
                BigDecimal.valueOf(p.damages()));
        int endKm = rental.getStartKm() + p.km();
        rental.close(end, endKm, p.damages() > 0 ? ReturnStatus.PROBLEMS : ReturnStatus.OK, price, operator);
        car.setMileage(endKm);
        if (p.damages() > 0) {
            Protocol protocol = protocol(rental, ProtocolType.RETURN, operator, end, endKm, 60, "Нова щета при връщане.");
            ProtocolDamage damage = new ProtocolDamage();
            damage.setProtocol(protocol);
            damage.setPart("Предна броня");
            damage.setDescription("Одраскана и напукана при паркиране");
            damage.setCost(BigDecimal.valueOf(p.damages()));
            protocol.getDamages().add(damage);
            protocols.save(protocol);
        }
        ClientRating rating = new ClientRating();
        rating.setRental(rental);
        rating.setScore(p.score());
        rating.setComment("");
        ratings.save(rating);
        // Приключването трябва да стигне до базата преди следващото отдаване на същия автомобил.
        rentals.flush();
    }

    private void active(Car car, Client client, AppUser operator, Instant start, Instant plannedEnd) {
        rental(car, client, operator, start, plannedEnd);
    }

    // Създава отдаване с протокол, преди да е върнат автомобилът.
    private Rental rental(Car car, Client client, AppUser operator, Instant start, Instant plannedEnd) {
        ClassRate rate = rates.findByCompanyIdAndCarClass(car.getCompany().getId(), car.getCarClass()).orElseThrow();
        Rental r = new Rental();
        r.setCompany(car.getCompany());
        r.setCar(car);
        r.setClient(client);
        r.setIssuedBy(operator);
        r.setStartAt(start);
        r.setPlannedEnd(plannedEnd);
        r.setStartKm(car.getMileage());
        r.setDayRate(rate.getPricePerDay());
        r.setKmRate(rate.getPricePerKm());
        rentals.save(r);
        protocols.save(protocol(r, ProtocolType.ISSUE, operator, start, car.getMileage(), 100, "Чист, с пълно оборудване."));
        return r;
    }

    private Protocol protocol(Rental rental, ProtocolType type, AppUser operator, Instant at, int mileage, int fuel,
            String notes) {
        Protocol p = new Protocol();
        p.setRental(rental);
        p.setType(type);
        p.setCreatedBy(operator);
        p.setCreatedAt(at);
        p.setMileage(mileage);
        p.setFuelLevel(fuel);
        p.setNotes(notes);
        return p;
    }
}
