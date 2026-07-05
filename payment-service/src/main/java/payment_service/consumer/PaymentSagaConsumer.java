package payment_service.consumer;

import payment_service.config.SagaRabbitMQConfig;
import payment_service.entity.Payment;
import payment_service.event.*;
import payment_service.repository.PaymentRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Lado do payment-service na saga: escuta o pedido de pagamento do
 * booking-service e a compensação (cancelamento) — nunca chama o booking-service
 * diretamente, só reage a eventos e publica os próprios.
 */
@Component
public class PaymentSagaConsumer {

    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_REFUNDED = "REFUNDED";

    private final PaymentRepository repository;
    private final RabbitTemplate rabbitTemplate;

    @Value("${payment.fail-for-amount-greater-than:5000}")
    private BigDecimal failForAmountGreaterThan;

    @Value("${payment.poison-property-id:999}")
    private Long poisonPropertyId;

    public PaymentSagaConsumer(PaymentRepository repository, RabbitTemplate rabbitTemplate) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = SagaRabbitMQConfig.RESERVA_PAGAMENTO_QUEUE)
    public void processPayment(ReservaPagamentoEvent event) {
        // "Poison message" simulada de propósito: sempre lança exceção pra esse
        // propertyId específico, forçando o Spring AMQP a tentar de novo (retry
        // configurado em application.properties) e, esgotadas as tentativas,
        // mandar a mensagem pra reserva.pagamento.dlq. Serve só pra estudar esse
        // comportamento sob demanda, sem precisar de um erro real acontecer.
        if (event.getPropertyId().equals(poisonPropertyId)) {
            System.out.println("[SAGA][payment-service] Poison message detectada. propertyId=" + event.getPropertyId());
            throw new IllegalStateException("Poison message simulada para propertyId=" + event.getPropertyId());
        }

        if (event.getTotalAmount().compareTo(failForAmountGreaterThan) > 0) {
            String reason = "Pagamento recusado para valor maior que " + failForAmountGreaterThan;
            repository.save(new Payment(event.getBookingId(), STATUS_FAILED, null, reason, LocalDateTime.now()));

            rabbitTemplate.convertAndSend(
                    SagaRabbitMQConfig.RESERVA_EXCHANGE,
                    SagaRabbitMQConfig.PAGAMENTO_RECUSADO_KEY,
                    new PagamentoRecusadoEvent(event.getBookingId(), reason)
            );

            System.out.println("[SAGA][payment-service] Pagamento recusado para bookingId=" + event.getBookingId());
            return;
        }

        String authorizationCode = UUID.randomUUID().toString();
        repository.save(new Payment(event.getBookingId(), STATUS_APPROVED, authorizationCode, null, LocalDateTime.now()));

        rabbitTemplate.convertAndSend(
                SagaRabbitMQConfig.RESERVA_EXCHANGE,
                SagaRabbitMQConfig.PAGAMENTO_APROVADO_KEY,
                new PagamentoAprovadoEvent(event.getBookingId(), authorizationCode)
        );

        System.out.println("[SAGA][payment-service] Pagamento aprovado para bookingId=" + event.getBookingId());
    }

    /**
     * Compensação da saga: reserva.cancelada chega tanto de um pagamento recusado
     * (nesse caso não tinha pagamento aprovado, então não faz nada) quanto de um
     * cancelamento manual de reserva já CONFIRMED (nesse caso existe um pagamento
     * APPROVED, e o dinheiro precisa "voltar" — daí o estorno).
     */
    @RabbitListener(queues = SagaRabbitMQConfig.RESERVA_CANCELADA_QUEUE)
    public void refundIfApproved(ReservaCanceladaEvent event) {
        repository.findFirstByBookingIdAndStatusOrderByCreatedAtDesc(event.getBookingId(), STATUS_APPROVED)
                .ifPresentOrElse(payment -> {
                    payment.setStatus(STATUS_REFUNDED);
                    repository.save(payment);

                    String refundReference = UUID.randomUUID().toString();
                    rabbitTemplate.convertAndSend(
                            SagaRabbitMQConfig.RESERVA_EXCHANGE,
                            SagaRabbitMQConfig.PAGAMENTO_ESTORNADO_KEY,
                            new PagamentoEstornadoEvent(event.getBookingId(), refundReference)
                    );

                    System.out.println("[SAGA][payment-service] Pagamento estornado para bookingId=" + event.getBookingId());
                }, () -> System.out.println("[SAGA][payment-service] Reserva cancelada sem pagamento aprovado, nada a estornar. bookingId=" + event.getBookingId()));
    }
}
