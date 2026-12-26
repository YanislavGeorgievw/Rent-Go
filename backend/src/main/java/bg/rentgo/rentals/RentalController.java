package bg.rentgo.rentals;

import bg.rentgo.pricing.PriceBreakdown;
import bg.rentgo.rentals.RentalRequests.*;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rentals")
@RequiredArgsConstructor
public class RentalController {

    private final RentalService service;

    @GetMapping
    public List<RentalSummary> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public RentalDetails get(@PathVariable Long id) {
        return service.details(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RentalDetails issue(@Valid @RequestBody IssueRequest request) {
        return service.issue(request);
    }

    @PostMapping("/{id}/price-preview")
    public PriceBreakdown preview(@PathVariable Long id, @Valid @RequestBody PreviewRequest request) {
        return service.preview(id, request);
    }

    @PostMapping("/{id}/return")
    public RentalDetails returnCar(@PathVariable Long id, @Valid @RequestBody ReturnRequest request) {
        return service.returnCar(id, request);
    }
}
