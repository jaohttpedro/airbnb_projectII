package payment_service.dto;

import payment_service.entity.Payment;

import java.time.LocalDateTime;

public class PaymentResponse {

    private Long id;
    private Long bookingId;
    private String status;
    private String authorizationCode;
    private String reason;
    private LocalDateTime createdAt;

    public static PaymentResponse from(Payment payment) {
        PaymentResponse response = new PaymentResponse();
        response.id = payment.getId();
        response.bookingId = payment.getBookingId();
        response.status = payment.getStatus();
        response.authorizationCode = payment.getAuthorizationCode();
        response.reason = payment.getReason();
        response.createdAt = payment.getCreatedAt();
        return response;
    }

    public Long getId() {
        return id;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public String getStatus() {
        return status;
    }

    public String getAuthorizationCode() {
        return authorizationCode;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
