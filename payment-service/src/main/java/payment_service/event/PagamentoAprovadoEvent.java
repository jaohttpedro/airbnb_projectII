package payment_service.event;

public class PagamentoAprovadoEvent {
    private Long bookingId;
    private String authorizationCode;

    public PagamentoAprovadoEvent() {}

    public PagamentoAprovadoEvent(Long bookingId, String authorizationCode) {
        this.bookingId = bookingId;
        this.authorizationCode = authorizationCode;
    }

    public Long getBookingId() { return bookingId; }
    public String getAuthorizationCode() { return authorizationCode; }
}
