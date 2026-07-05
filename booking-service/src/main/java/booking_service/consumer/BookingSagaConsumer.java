package booking_service.consumer;

import booking_service.config.SagaRabbitMQConfig;
import booking_service.entity.Booking;
import booking_service.entity.BookingStatus;
import booking_service.event.PagamentoAprovadoEvent;
import booking_service.event.PagamentoEstornadoEvent;
import booking_service.event.PagamentoRecusadoEvent;
import booking_service.event.ReservaCanceladaEvent;
import booking_service.event.ReservaFinalizadaEvent;
import booking_service.repository.BookingRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Lado do booking-service na saga: reage aos eventos que o payment-service
 * publica. Cada @RabbitListener aqui é o "próximo passo" depois que o
 * payment-service decide algo — o booking nunca chama o payment diretamente,
 * só reage a eventos (é isso que caracteriza uma saga por coreografia, sem
 * orquestrador central).
 */
@Component
public class BookingSagaConsumer {

    private final BookingRepository repository;
    private final RabbitTemplate rabbitTemplate;

    public BookingSagaConsumer(BookingRepository repository, RabbitTemplate rabbitTemplate) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
    }

    // Pagamento aprovado -> confirma a reserva e avisa que a saga terminou com sucesso
    @RabbitListener(queues = SagaRabbitMQConfig.PAGAMENTO_APROVADO_QUEUE)
    public void confirmBooking(PagamentoAprovadoEvent event) {
        Booking booking = repository.findById(event.getBookingId()).orElseThrow();
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setMessage("Reserva confirmada. Pagamento aprovado: " + event.getAuthorizationCode());
        repository.save(booking);

        rabbitTemplate.convertAndSend(
                SagaRabbitMQConfig.RESERVA_EXCHANGE,
                SagaRabbitMQConfig.RESERVA_FINALIZADA_KEY,
                new ReservaFinalizadaEvent(event.getBookingId())
        );

        System.out.println("[SAGA][booking-service] Reserva confirmada. bookingId=" + event.getBookingId());
    }

    // Pagamento recusado -> cancela a reserva e publica reserva.cancelada
    // (o payment-service escuta esse mesmo evento pra saber se precisa estornar)
    @RabbitListener(queues = SagaRabbitMQConfig.PAGAMENTO_RECUSADO_QUEUE)
    public void cancelBookingByPaymentFailure(PagamentoRecusadoEvent event) {
        Booking booking = repository.findById(event.getBookingId()).orElseThrow();
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setMessage("Reserva cancelada. Motivo: " + event.getReason());
        repository.save(booking);

        rabbitTemplate.convertAndSend(
                SagaRabbitMQConfig.RESERVA_EXCHANGE,
                SagaRabbitMQConfig.RESERVA_CANCELADA_KEY,
                new ReservaCanceladaEvent(event.getBookingId(), event.getReason())
        );

        System.out.println("[SAGA][booking-service] Reserva cancelada por falha no pagamento. bookingId=" + event.getBookingId());
    }

    // Confirmação de estorno: só acontece depois de um cancelamento manual
    // (ver BookingService.cancel()) numa reserva que já tinha pagamento aprovado
    @RabbitListener(queues = SagaRabbitMQConfig.PAGAMENTO_ESTORNADO_QUEUE)
    public void markRefunded(PagamentoEstornadoEvent event) {
        Booking booking = repository.findById(event.getBookingId()).orElseThrow();
        booking.setStatus(BookingStatus.REFUNDED);
        booking.setMessage("Reserva estornada. Referência: " + event.getRefundReference());
        repository.save(booking);

        System.out.println("[SAGA][booking-service] Reserva estornada. bookingId=" + event.getBookingId());
    }
}
