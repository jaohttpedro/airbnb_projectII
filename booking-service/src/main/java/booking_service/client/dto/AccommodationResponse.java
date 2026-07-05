package booking_service.client.dto;

import java.math.BigDecimal;

public class AccommodationResponse {

    private Long id;
    private String title;
    private String city;
    private BigDecimal pricePerNight;
    private Integer capacity;

    public AccommodationResponse() {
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
