package bg.rentgo.cars;

import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import java.util.List;

public record CarResponse(Long id, String plate, String brand, String model, int year, CarClass carClass,
                          CarCategory category, Fuel fuel, Transmission transmission, int seats, String color,
                          boolean smoker, int mileage, boolean active, List<Long> photoIds) {

    public static CarResponse from(Car c) {
        return new CarResponse(c.getId(), c.getPlate(), c.getBrand(), c.getModel(), c.getYear(), c.getCarClass(),
                c.getCategory(), c.getFuel(), c.getTransmission(), c.getSeats(), c.getColor(), c.isSmoker(),
                c.getMileage(), c.isActive(), c.getPhotos().stream().map(CarPhoto::getId).toList());
    }
}
