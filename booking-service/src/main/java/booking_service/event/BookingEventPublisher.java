package booking_service.event;

import booking_service.config.SagaRabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class BookingEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public BookingEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishReservaPagamento(ReservaPagamentoEvent event) {
        rabbitTemplate.convertAndSend(
                SagaRabbitMQConfig.RESERVA_EXCHANGE,
                SagaRabbitMQConfig.RESERVA_PAGAMENTO_KEY,
                event
        );
    }

    public void publishReservaCancelada(ReservaCanceladaEvent event) {
        rabbitTemplate.convertAndSend(
                SagaRabbitMQConfig.RESERVA_EXCHANGE,
                SagaRabbitMQConfig.RESERVA_CANCELADA_KEY,
                event
        );
    }

    public void publishReservaFinalizada(ReservaFinalizadaEvent event) {
        rabbitTemplate.convertAndSend(
                SagaRabbitMQConfig.RESERVA_EXCHANGE,
                SagaRabbitMQConfig.RESERVA_FINALIZADA_KEY,
                event
        );
    }
}
