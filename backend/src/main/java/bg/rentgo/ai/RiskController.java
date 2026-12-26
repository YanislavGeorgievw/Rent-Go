package bg.rentgo.ai;

import bg.rentgo.clients.ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RiskController {

    private final RiskService risks;
    private final ClientService clients;

    // Проверява първо, че клиентът е на собствената фирма.
    @GetMapping("/api/clients/{id}/risk")
    public RiskResult risk(@PathVariable Long id) {
        return risks.assess(clients.get(id).getId());
    }
}
