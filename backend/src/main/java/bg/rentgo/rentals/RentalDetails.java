package bg.rentgo.rentals;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record RentalDetails(RentalSummary summary, String companyName, String licenceNumber, int startKm,
                            Integer endKm, BigDecimal dayRate, BigDecimal kmRate, Integer days,
                            BigDecimal damagesTotal, String returnedBy, Integer score, String comment,
                            List<ProtocolView> protocols) {

    public record DamageView(String part, String description, BigDecimal cost) {
    }

    public record ProtocolView(ProtocolType type, int mileage, int fuelLevel, String notes, String createdBy,
                               Instant createdAt, List<DamageView> damages) {

        static ProtocolView from(Protocol p) {
            return new ProtocolView(p.getType(), p.getMileage(), p.getFuelLevel(), p.getNotes(),
                    p.getCreatedBy().getFullName(), p.getCreatedAt(), p.getDamages().stream()
                    .map(d -> new DamageView(d.getPart(), d.getDescription(), d.getCost())).toList());
        }
    }
}
