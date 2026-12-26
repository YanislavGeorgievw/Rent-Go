package bg.rentgo.cars;

import bg.rentgo.common.ApiException;
import bg.rentgo.common.FileStorage;
import bg.rentgo.users.CurrentUser;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class CarService {

    private static final int MAX_PHOTOS = 8;

    private final CarRepository cars;
    private final CarPhotoRepository photos;
    private final FileStorage storage;
    private final CurrentUser currentUser;
    private final Clock clock;

    public record PhotoContent(byte[] bytes, String contentType) {
    }

    // Търси автомобили на собствената фирма.
    @Transactional(readOnly = true)
    public List<CarResponse> search(CarFilter filter) {
        return cars.findAll(filter.toSpecification(currentUser.companyId()), Sort.by("brand", "model", "plate"))
                .stream().map(CarResponse::from).toList();
    }

    // Намира автомобил на собствената фирма.
    @Transactional(readOnly = true)
    public Car get(Long id) {
        return cars.findByIdAndCompanyId(id, currentUser.companyId())
                .orElseThrow(() -> ApiException.notFound("Автомобилът не е намерен."));
    }

    // Връща данните за показване заедно със снимките.
    @Transactional(readOnly = true)
    public CarResponse details(Long id) {
        return CarResponse.from(get(id));
    }

    // Регистрира нов автомобил.
    public CarResponse create(CarRequest request) {
        Car car = new Car();
        car.setCompany(currentUser.get().getCompany());
        return save(car, request);
    }

    // Променя данните на автомобил.
    public CarResponse update(Long id, CarRequest request) {
        return save(get(id), request);
    }

    // Активира или деактивира автомобил.
    public CarResponse setActive(Long id, boolean active) {
        Car car = get(id);
        car.setActive(active);
        return CarResponse.from(car);
    }

    // Добавя снимка към автомобил.
    public Long addPhoto(Long carId, MultipartFile file) {
        Car car = get(carId);
        if (photos.countByCarId(carId) >= MAX_PHOTOS) {
            throw ApiException.conflict("Автомобилът вече има " + MAX_PHOTOS + " снимки.");
        }
        var stored = storage.saveImage(file);
        CarPhoto photo = new CarPhoto();
        photo.setCar(car);
        photo.setFileName(stored.fileName());
        photo.setContentType(stored.contentType());
        return photos.save(photo).getId();
    }

    // Чете снимка на автомобил от собствената фирма.
    @Transactional(readOnly = true)
    public PhotoContent readPhoto(Long carId, Long photoId) {
        CarPhoto photo = getPhoto(carId, photoId);
        return new PhotoContent(storage.read(photo.getFileName()), photo.getContentType());
    }

    // Изтрива снимката от базата и от диска.
    public void deletePhoto(Long carId, Long photoId) {
        CarPhoto photo = getPhoto(carId, photoId);
        photos.delete(photo);
        photos.flush();
        storage.delete(photo.getFileName());
    }

    private CarPhoto getPhoto(Long carId, Long photoId) {
        return photos.findByIdAndCarIdAndCarCompanyId(photoId, carId, currentUser.companyId())
                .orElseThrow(() -> ApiException.notFound("Снимката не е намерена."));
    }

    // Проверява номера и годината и записва данните.
    private CarResponse save(Car car, CarRequest r) {
        String plate = Plates.normalize(r.plate());
        if (!plate.matches("[A-ZА-Я0-9]{4,10}")) {
            throw ApiException.invalid("plate", "Номерът съдържа от 4 до 10 букви и цифри.");
        }
        if (r.year() > LocalDate.now(clock).getYear() + 1) {
            throw ApiException.invalid("year", "Годината е в бъдещето.");
        }
        cars.findByPlate(plate).filter(other -> !other.getId().equals(car.getId())).ifPresent(other -> {
            throw ApiException.conflict("plate", "Вече има автомобил с този номер.");
        });
        car.setPlate(plate);
        car.setBrand(r.brand().strip());
        car.setModel(r.model().strip());
        car.setYear(r.year());
        car.setCarClass(r.carClass());
        car.setCategory(r.category());
        car.setFuel(r.fuel());
        car.setTransmission(r.transmission());
        car.setSeats(r.seats());
        car.setColor(r.color());
        car.setSmoker(r.smoker());
        car.setMileage(r.mileage());
        return CarResponse.from(cars.save(car));
    }
}
