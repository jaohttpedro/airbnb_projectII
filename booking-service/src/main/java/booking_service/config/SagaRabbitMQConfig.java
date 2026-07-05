package booking_service.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declara toda a topologia do RabbitMQ usada na saga: 1 exchange principal
 * (reserva.exchange), 1 dead letter exchange (reserva.dlx) e, pra cada evento
 * da saga, um par fila-principal + fila-DLQ.
 *
 * Essa classe existe idêntica no booking-service e no payment-service: como o
 * RabbitMQ não reclama de declarar de novo algo que já existe (é idempotente,
 * desde que os argumentos batam), cada serviço "garante" que a topologia
 * inteira existe assim que sobe, não importa a ordem que os serviços iniciem.
 */
@Configuration
public class SagaRabbitMQConfig {

    public static final String RESERVA_EXCHANGE = "reserva.exchange";
    public static final String RESERVA_DLX = "reserva.dlx";

    public static final String RESERVA_PAGAMENTO_QUEUE = "reserva.pagamento.queue";
    public static final String PAGAMENTO_APROVADO_QUEUE = "pagamento.aprovado.queue";
    public static final String PAGAMENTO_RECUSADO_QUEUE = "pagamento.recusado.queue";
    public static final String PAGAMENTO_ESTORNADO_QUEUE = "pagamento.estornado.queue";
    public static final String RESERVA_CANCELADA_QUEUE = "reserva.cancelada.queue";
    public static final String RESERVA_FINALIZADA_QUEUE = "reserva.finalizada.queue";

    public static final String RESERVA_PAGAMENTO_DLQ = "reserva.pagamento.dlq";
    public static final String PAGAMENTO_APROVADO_DLQ = "pagamento.aprovado.dlq";
    public static final String PAGAMENTO_RECUSADO_DLQ = "pagamento.recusado.dlq";
    public static final String PAGAMENTO_ESTORNADO_DLQ = "pagamento.estornado.dlq";
    public static final String RESERVA_CANCELADA_DLQ = "reserva.cancelada.dlq";
    public static final String RESERVA_FINALIZADA_DLQ = "reserva.finalizada.dlq";

    public static final String RESERVA_PAGAMENTO_KEY = "reserva.pagamento";
    public static final String PAGAMENTO_APROVADO_KEY = "pagamento.aprovado";
    public static final String PAGAMENTO_RECUSADO_KEY = "pagamento.recusado";
    public static final String PAGAMENTO_ESTORNADO_KEY = "pagamento.estornado";
    public static final String RESERVA_CANCELADA_KEY = "reserva.cancelada";
    public static final String RESERVA_FINALIZADA_KEY = "reserva.finalizada";

    @Bean
    public DirectExchange reservaExchange() {
        return new DirectExchange(RESERVA_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange reservaDeadLetterExchange() {
        return new DirectExchange(RESERVA_DLX, true, false);
    }

    /**
     * Cria uma fila "principal" já configurada pra encaminhar sozinha pra DLQ.
     * x-dead-letter-exchange/routing-key são lidos pelo próprio RabbitMQ: quando
     * uma mensagem dessa fila é rejeitada (nack) após esgotar as tentativas de
     * retry do Spring, o broker a redireciona automaticamente pro DLX com essa
     * routing key — não é o código Java que faz esse encaminhamento, é o broker.
     */
    private Queue queueWithDlq(String queueName, String dlqRoutingKey) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", RESERVA_DLX)
                .withArgument("x-dead-letter-routing-key", dlqRoutingKey)
                .build();
    }

    // Filas principais (uma por evento da saga), cada uma já ligada à sua DLQ
    @Bean public Queue reservaPagamentoQueue() { return queueWithDlq(RESERVA_PAGAMENTO_QUEUE, RESERVA_PAGAMENTO_KEY + ".dlq"); }
    @Bean public Queue pagamentoAprovadoQueue() { return queueWithDlq(PAGAMENTO_APROVADO_QUEUE, PAGAMENTO_APROVADO_KEY + ".dlq"); }
    @Bean public Queue pagamentoRecusadoQueue() { return queueWithDlq(PAGAMENTO_RECUSADO_QUEUE, PAGAMENTO_RECUSADO_KEY + ".dlq"); }
    @Bean public Queue pagamentoEstornadoQueue() { return queueWithDlq(PAGAMENTO_ESTORNADO_QUEUE, PAGAMENTO_ESTORNADO_KEY + ".dlq"); }
    @Bean public Queue reservaCanceladaQueue() { return queueWithDlq(RESERVA_CANCELADA_QUEUE, RESERVA_CANCELADA_KEY + ".dlq"); }
    @Bean public Queue reservaFinalizadaQueue() { return queueWithDlq(RESERVA_FINALIZADA_QUEUE, RESERVA_FINALIZADA_KEY + ".dlq"); }

    // Filas de DLQ: simples, sem redirecionamento nenhum — é fim de linha
    @Bean public Queue reservaPagamentoDlq() { return QueueBuilder.durable(RESERVA_PAGAMENTO_DLQ).build(); }
    @Bean public Queue pagamentoAprovadoDlq() { return QueueBuilder.durable(PAGAMENTO_APROVADO_DLQ).build(); }
    @Bean public Queue pagamentoRecusadoDlq() { return QueueBuilder.durable(PAGAMENTO_RECUSADO_DLQ).build(); }
    @Bean public Queue pagamentoEstornadoDlq() { return QueueBuilder.durable(PAGAMENTO_ESTORNADO_DLQ).build(); }
    @Bean public Queue reservaCanceladaDlq() { return QueueBuilder.durable(RESERVA_CANCELADA_DLQ).build(); }
    @Bean public Queue reservaFinalizadaDlq() { return QueueBuilder.durable(RESERVA_FINALIZADA_DLQ).build(); }

    // Liga cada fila principal à exchange principal pela sua routing key
    @Bean public Binding reservaPagamentoBinding() { return BindingBuilder.bind(reservaPagamentoQueue()).to(reservaExchange()).with(RESERVA_PAGAMENTO_KEY); }
    @Bean public Binding pagamentoAprovadoBinding() { return BindingBuilder.bind(pagamentoAprovadoQueue()).to(reservaExchange()).with(PAGAMENTO_APROVADO_KEY); }
    @Bean public Binding pagamentoRecusadoBinding() { return BindingBuilder.bind(pagamentoRecusadoQueue()).to(reservaExchange()).with(PAGAMENTO_RECUSADO_KEY); }
    @Bean public Binding pagamentoEstornadoBinding() { return BindingBuilder.bind(pagamentoEstornadoQueue()).to(reservaExchange()).with(PAGAMENTO_ESTORNADO_KEY); }
    @Bean public Binding reservaCanceladaBinding() { return BindingBuilder.bind(reservaCanceladaQueue()).to(reservaExchange()).with(RESERVA_CANCELADA_KEY); }
    @Bean public Binding reservaFinalizadaBinding() { return BindingBuilder.bind(reservaFinalizadaQueue()).to(reservaExchange()).with(RESERVA_FINALIZADA_KEY); }

    // Liga cada DLQ ao dead letter exchange pela routing key ".dlq" correspondente
    @Bean public Binding reservaPagamentoDlqBinding() { return BindingBuilder.bind(reservaPagamentoDlq()).to(reservaDeadLetterExchange()).with(RESERVA_PAGAMENTO_KEY + ".dlq"); }
    @Bean public Binding pagamentoAprovadoDlqBinding() { return BindingBuilder.bind(pagamentoAprovadoDlq()).to(reservaDeadLetterExchange()).with(PAGAMENTO_APROVADO_KEY + ".dlq"); }
    @Bean public Binding pagamentoRecusadoDlqBinding() { return BindingBuilder.bind(pagamentoRecusadoDlq()).to(reservaDeadLetterExchange()).with(PAGAMENTO_RECUSADO_KEY + ".dlq"); }
    @Bean public Binding pagamentoEstornadoDlqBinding() { return BindingBuilder.bind(pagamentoEstornadoDlq()).to(reservaDeadLetterExchange()).with(PAGAMENTO_ESTORNADO_KEY + ".dlq"); }
    @Bean public Binding reservaCanceladaDlqBinding() { return BindingBuilder.bind(reservaCanceladaDlq()).to(reservaDeadLetterExchange()).with(RESERVA_CANCELADA_KEY + ".dlq"); }
    @Bean public Binding reservaFinalizadaDlqBinding() { return BindingBuilder.bind(reservaFinalizadaDlq()).to(reservaDeadLetterExchange()).with(RESERVA_FINALIZADA_KEY + ".dlq"); }

    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
