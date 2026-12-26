package bg.rentgo.pricing;

import bg.rentgo.common.CarClass;
import java.math.BigDecimal;

public record RateResponse(CarClass carClass, BigDecimal pricePerDay, BigDecimal pricePerKm) {

    static RateResponse from(ClassRate r) {
        return new RateResponse(r.getCarClass(), r.getPricePerDay(), r.getPricePerKm());
    }
}
