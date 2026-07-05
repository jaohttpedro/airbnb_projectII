package payment_service.event;

public class ReservaCanceladaEvent {
    private Long bookingId;
    private String reason;

    public ReservaCanceladaEvent() {}

    public ReservaCanceladaEvent(Long bookingId, String reason) {
        this.bookingId = bookingId;
        this.reason = reason;
    }

    public Long getBookingId() { return bookingId; }
    public String getReason() { return reason; }
}
