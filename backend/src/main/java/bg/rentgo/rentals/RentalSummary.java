package bg.rentgo.rentals;

import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import java.math.BigDecimal;
import java.time.Instant;

public record RentalSummary(Long id, Long carId, String carName, String plate, CarClass carClass,
                            CarCategory category, String color, Long clientId, String clientName, String clientPhone,
                            Instant startAt, Instant plannedEnd, Instant actualEnd, RentalStatus status,
                            boolean overdue, boolean late, ReturnStatus returnStatus, BigDecimal totalPrice,
                            String issuedBy) {

    static RentalSummary from(Rental r, Instant now) {
        var car = r.getCar();
        var client = r.getClient();
        return new RentalSummary(r.getId(), car.getId(), car.getBrand() + " " + car.getModel(), car.getPlate(),
                car.getCarClass(), car.getCategory(), car.getColor(), client.getId(), client.getFullName(),
                client.getPhone(), r.getStartAt(), r.getPlannedEnd(), r.getActualEnd(), r.getStatus(),
                r.isOverdue(now), r.isLate(), r.getReturnStatus(), r.getTotalPrice(), r.getIssuedBy().getFullName());
    }
}
