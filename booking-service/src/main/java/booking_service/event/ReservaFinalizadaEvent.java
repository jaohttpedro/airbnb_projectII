package booking_service.event;

public class ReservaFinalizadaEvent {
    private Long bookingId;

    public ReservaFinalizadaEvent() {}

    public ReservaFinalizadaEvent(Long bookingId) {
        this.bookingId = bookingId;
    }

    public Long getBookingId() { return bookingId; }
}
