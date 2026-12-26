package bg.rentgo.pricing;

import bg.rentgo.common.CarClass;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/class-rates")
@RequiredArgsConstructor
public class RateController {

    private final RateService service;

    @GetMapping
    public List<RateResponse> list() {
        return service.list();
    }

    @PutMapping("/{carClass}")
    public RateResponse set(@PathVariable CarClass carClass, @Valid @RequestBody RateRequest request) {
        return service.set(carClass, request);
    }
}
