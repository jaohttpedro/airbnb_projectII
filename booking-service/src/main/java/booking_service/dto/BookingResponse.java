package booking_service.dto;

import booking_service.entity.Booking;
import booking_service.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class BookingResponse {

    private Long id;
    private Long userId;
    private Long propertyId;
    private String guestName;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private BigDecimal totalAmount;
    private BookingStatus status;
    private String message;
    private LocalDateTime createdAt;

    public static BookingResponse from(Booking booking) {
        BookingResponse response = new BookingResponse();
        response.id = booking.getId();
        response.userId = booking.getUserId();
        response.propertyId = booking.getPropertyId();
        response.guestName = booking.getGuestName();
        response.checkIn = booking.getCheckIn();
        response.checkOut = booking.getCheckOut();
        response.totalAmount = booking.getTotalAmount();
        response.status = booking.getStatus();
        response.message = booking.getMessage();
        response.createdAt = booking.getCreatedAt();
        return response;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public String getGuestName() {
        return guestName;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
