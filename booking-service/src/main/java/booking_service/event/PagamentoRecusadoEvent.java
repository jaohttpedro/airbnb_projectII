package booking_service.event;

public class PagamentoRecusadoEvent {
    private Long bookingId;
    private String reason;

    public PagamentoRecusadoEvent() {}

    public PagamentoRecusadoEvent(Long bookingId, String reason) {
        this.bookingId = bookingId;
        this.reason = reason;
    }

    public Long getBookingId() { return bookingId; }
    public String getReason() { return reason; }
}
