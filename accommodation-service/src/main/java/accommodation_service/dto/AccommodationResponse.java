package accommodation_service.dto;

import accommodation_service.entity.Accommodation;

import java.math.BigDecimal;

public class AccommodationResponse {

    private Long id;
    private String title;
    private String city;
    private BigDecimal pricePerNight;
    private Integer capacity;

    public static AccommodationResponse from(Accommodation accommodation) {
        AccommodationResponse response = new AccommodationResponse();
        response.id = accommodation.getId();
        response.title = accommodation.getTitle();
        response.city = accommodation.getCity();
        response.pricePerNight = accommodation.getPricePerNight();
        response.capacity = accommodation.getCapacity();
        return response;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCity() {
        return city;
    }

    public BigDecimal getPricePerNight() {
        return pricePerNight;
    }

    public Integer getCapacity() {
        return capacity;
    }
}
