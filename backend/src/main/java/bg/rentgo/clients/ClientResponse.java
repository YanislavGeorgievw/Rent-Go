package bg.rentgo.clients;

import java.time.Instant;

public record ClientResponse(Long id, String fullName, String licenceNumber, String phone, String email,
                             boolean active, Instant createdAt) {

    public static ClientResponse from(Client c) {
        return new ClientResponse(c.getId(), c.getFullName(), c.getLicenceNumber(), c.getPhone(), c.getEmail(),
                c.isActive(), c.getCreatedAt());
    }
}
