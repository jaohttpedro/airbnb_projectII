package booking_service.event;

public class PagamentoEstornadoEvent {
    private Long bookingId;
    private String refundReference;

    public PagamentoEstornadoEvent() {}

    public PagamentoEstornadoEvent(Long bookingId, String refundReference) {
        this.bookingId = bookingId;
        this.refundReference = refundReference;
    }

    public Long getBookingId() { return bookingId; }
    public String getRefundReference() { return refundReference; }
}
