package payment_service.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ReservaPagamentoEvent {
    private Long bookingId;
    private Long propertyId;
    private String guestName;
    private BigDecimal totalAmount;
    private LocalDateTime createdAt;

    public ReservaPagamentoEvent() {}

    public ReservaPagamentoEvent(Long bookingId, Long propertyId, String guestName, BigDecimal totalAmount, LocalDateTime createdAt) {
        this.bookingId = bookingId;
        this.propertyId = propertyId;
        this.guestName = guestName;
        this.totalAmount = totalAmount;
        this.createdAt = createdAt;
    }

    public Long getBookingId() { return bookingId; }
    public Long getPropertyId() { return propertyId; }
    public String getGuestName() { return guestName; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
