package bg.rentgo.reports;

import bg.rentgo.reports.ReportRows.*;
import bg.rentgo.reports.ReportService.StatisticsFilter;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService service;

    @GetMapping("/available-cars")
    public List<AvailableCar> availableCars(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return service.availableCars(from, to);
    }

    @GetMapping("/rental-history")
    public List<HistoryRow> history(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return service.history(from, to);
    }

    @GetMapping("/operators")
    public List<OperatorRow> operators(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return service.operators(from, to);
    }

    @GetMapping("/client-ratings")
    public List<ClientRow> clients(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return service.clients(from, to);
    }

    @GetMapping("/statistics")
    public Statistics statistics(@RequestParam LocalDate from, @RequestParam LocalDate to,
            @ModelAttribute StatisticsFilter filter) {
        return service.statistics(from, to, filter);
    }
}
