package bg.rentgo.cars;

import bg.rentgo.common.CarCategory;
import bg.rentgo.common.CarClass;
import bg.rentgo.companies.Company;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

@Entity
@Getter
@Setter
public class Car {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private Company company;
    private String plate;
    private String brand;
    private String model;
    private int year;
    @Enumerated(EnumType.STRING)
    private CarClass carClass;
    @Enumerated(EnumType.STRING)
    private CarCategory category;
    @Enumerated(EnumType.STRING)
    private Fuel fuel;
    @Enumerated(EnumType.STRING)
    private Transmission transmission;
    private int seats;
    private String color;
    private boolean smoker;
    private int mileage;
    private boolean active = true;
    @OneToMany(mappedBy = "car")
    @OrderBy("id")
    @BatchSize(size = 100)
    private List<CarPhoto> photos = new ArrayList<>();

    // Име за показване, например в известия.
    public String title() {
        return brand + " " + model + " (" + plate + ")";
    }
}
