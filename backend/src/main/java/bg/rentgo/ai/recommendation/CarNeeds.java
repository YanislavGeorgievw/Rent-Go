package bg.rentgo.ai.recommendation;

import bg.rentgo.cars.Fuel;
import bg.rentgo.cars.Transmission;
import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import java.math.BigDecimal;

/** Филтри, разпознати от текста. Празна стойност означава, че няма изискване. */
public record CarNeeds(CarClass carClass, CarCategory category, Boolean smoker, Fuel fuel,
                       Transmission transmission, Integer minSeats, BigDecimal maxPricePerDay) {

    public boolean isEmpty() {
        return carClass == null && category == null && smoker == null && fuel == null && transmission == null
                && minSeats == null && maxPricePerDay == null;
    }
}
