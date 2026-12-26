package bg.rentgo.clients;

import bg.rentgo.common.ApiException;
import bg.rentgo.users.CurrentUser;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ClientService {

    private final ClientRepository clients;
    private final CurrentUser currentUser;
    private final Clock clock;

    // Търси по име, телефон или номер на книжка само в собствената фирма.
    @Transactional(readOnly = true)
    public List<ClientResponse> search(String text) {
        String clean = text.strip().toLowerCase().replaceAll("[%_\\\\]", "");
        String pattern = "%" + (clean.matches("[+\\d ]+") ? clean.replace(" ", "") : clean) + "%";
        return clients.search(currentUser.companyId(), pattern).stream().map(ClientResponse::from).toList();
    }

    // Намира клиент на собствената фирма.
    @Transactional(readOnly = true)
    public Client get(Long id) {
        return clients.findByIdAndCompanyId(id, currentUser.companyId())
                .orElseThrow(() -> ApiException.notFound("Клиентът не е намерен."));
    }

    // Регистрира нов клиент.
    public ClientResponse create(ClientRequest request) {
        Client client = new Client();
        client.setCompany(currentUser.get().getCompany());
        client.setCreatedAt(clock.instant());
        return save(client, request);
    }

    // Променя данните на клиент.
    public ClientResponse update(Long id, ClientRequest request) {
        return save(get(id), request);
    }

    // Активира или деактивира клиент.
    public ClientResponse setActive(Long id, boolean active) {
        Client client = get(id);
        client.setActive(active);
        return ClientResponse.from(client);
    }

    // Проверява за повтаряща се книжка в рамките на фирмата и записва.
    private ClientResponse save(Client client, ClientRequest request) {
        String licence = request.licenceNumber().toUpperCase();
        clients.findByCompanyIdAndLicenceNumber(client.getCompany().getId(), licence)
                .filter(other -> !other.getId().equals(client.getId()))
                .ifPresent(other -> {
                    throw ApiException.conflict("licenceNumber", "Вече има клиент с тази книжка.");
                });
        client.setFullName(request.fullName().strip());
        client.setLicenceNumber(licence);
        client.setPhone(request.phone().strip());
        client.setEmail(request.email() == null || request.email().isBlank() ? null : request.email().strip());
        return ClientResponse.from(clients.save(client));
    }
}
