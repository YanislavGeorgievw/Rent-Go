package bg.rentgo.reports;

import bg.rentgo.common.ApiException;
import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import bg.rentgo.reports.ReportRows.*;
import bg.rentgo.users.CurrentUser;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Справките четат направо с SQL, защото сборовете се смятат в базата. Приходът се отчита по дата на връщане. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final JdbcClient jdbc;
    private final CurrentUser currentUser;
    private final Clock clock;

    public record StatisticsFilter(CarClass carClass, CarCategory category, String search, Boolean smoker) {
    }

    // Автомобили без отдаване, което застъпва периода. Просроченият автомобил се брои за зает.
    public List<AvailableCar> availableCars(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                select c.id, c.plate, c.brand, c.model, c.car_class, c.category, c.smoker, c.seats, c.color
                from car c
                where c.company_id = :company and c.active and not exists (
                    select 1 from rental r where r.car_id = c.id and r.start_at < :to
                      and (r.actual_end > :from
                           or r.status = 'ACTIVE' and (r.planned_end > :from or r.planned_end < :now)))
                order by c.brand, c.model, c.plate""").params(period(from, to)).query(AvailableCar.class).list();
    }

    // Всички отдавания, които застъпват периода.
    public List<HistoryRow> history(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                select r.id, c.id car_id, c.brand || ' ' || c.model car_name, c.plate, k.id client_id,
                       k.full_name client_name, r.start_at, r.planned_end, r.actual_end, r.status, r.return_status,
                       r.late, r.end_km - r.start_km kilometres, r.total_price
                from rental r join car c on c.id = r.car_id join client k on k.id = r.client_id
                where r.company_id = :company and r.start_at < :to
                  and coalesce(r.actual_end, greatest(r.planned_end, :now)) > :from
                order by r.start_at desc""").params(period(from, to)).query(HistoryRow.class).list();
    }

    // Работата на всеки оператор: отдадени, приети и приход от приетите.
    public List<OperatorRow> operators(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                select u.id, u.full_name, u.active,
                       (select count(*) from rental r where r.issued_by_id = u.id and r.company_id = :company
                          and r.start_at >= :from and r.start_at < :to) issued,
                       (select count(*) from rental r where r.returned_by_id = u.id and r.company_id = :company
                          and r.actual_end >= :from and r.actual_end < :to) returned,
                       (select coalesce(sum(r.total_price), 0) from rental r where r.returned_by_id = u.id
                          and r.company_id = :company and r.actual_end >= :from and r.actual_end < :to) revenue
                from app_user u where u.company_id = :company
                order by revenue desc, u.full_name""").params(period(from, to)).query(OperatorRow.class).list();
    }

    // Рейтинг на клиентите с приключени наеми в периода.
    public List<ClientRow> clients(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                select k.id, k.full_name, count(*) returned, round(avg(g.score), 2) average_score,
                       count(*) filter (where r.return_status = 'PROBLEMS') damages,
                       count(*) filter (where r.late) delays, sum(r.total_price) revenue
                from rental r join client k on k.id = r.client_id join client_rating g on g.rental_id = r.id
                where r.company_id = :company and r.actual_end >= :from and r.actual_end < :to
                group by k.id, k.full_name
                order by average_score desc, returned desc, k.full_name""")
                .params(period(from, to)).query(ClientRow.class).list();
    }

    // Статистика за приключените наеми по модел и по дни според филтрите.
    public Statistics statistics(LocalDate from, LocalDate to, StatisticsFilter filter) {
        Map<String, Object> params = period(from, to);
        StringBuilder where = new StringBuilder("""
                from rental r join car c on c.id = r.car_id
                where r.company_id = :company and r.actual_end >= :from and r.actual_end < :to
                """);
        if (filter.carClass() != null) {
            where.append(" and c.car_class = :carClass");
            params.put("carClass", filter.carClass().name());
        }
        if (filter.category() != null) {
            where.append(" and c.category = :category");
            params.put("category", filter.category().name());
        }
        if (filter.smoker() != null) {
            where.append(" and c.smoker = :smoker");
            params.put("smoker", filter.smoker());
        }
        if (filter.search() != null && !filter.search().isBlank()) {
            where.append(" and strpos(lower(c.brand || ' ' || c.model), :search) > 0");
            params.put("search", filter.search().strip().toLowerCase());
        }
        params.put("zone", clock.getZone().getId());
        List<ModelRow> models = jdbc.sql("""
                select c.brand, c.model, c.car_class, c.category, count(*) rentals, sum(r.days) days,
                       sum(r.end_km - r.start_km) kilometres, sum(r.total_price) revenue
                """ + where + " group by c.brand, c.model, c.car_class, c.category order by revenue desc")
                .params(params).query(ModelRow.class).list();
        List<DayRow> days = jdbc.sql("""
                select cast(r.actual_end at time zone :zone as date) "day", count(*) rentals,
                       sum(r.total_price) revenue
                """ + where + " group by 1 order by 1").params(params).query(DayRow.class).list();
        return new Statistics(models, days);
    }

    // Превръща избраните дати в моменти. Крайният ден е включен целият.
    private Map<String, Object> period(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw ApiException.invalid("to", "Краят на периода е преди началото.");
        }
        Map<String, Object> params = new HashMap<>();
        params.put("company", currentUser.companyId());
        params.put("from", from.atStartOfDay(clock.getZone()).toOffsetDateTime());
        params.put("to", to.plusDays(1).atStartOfDay(clock.getZone()).toOffsetDateTime());
        params.put("now", clock.instant().atOffset(ZoneOffset.UTC));
        return params;
    }
}
