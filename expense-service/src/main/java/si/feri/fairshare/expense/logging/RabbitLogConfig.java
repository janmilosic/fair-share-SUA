package si.feri.fairshare.expense.logging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exchange, queue in binding za loge (enake nastavitve v vseh storitvah, glej LOGGING.md).
 * RabbitAdmin jih deklarira v RabbitMQ ob zagonu in ob vsaki (ponovni) povezavi,
 * zato se logi ne izgubijo, tudi če Logging Service še ne teče.
 */
@Configuration
public class RabbitLogConfig {

    public static final String EXCHANGE = "fairshare-logs";
    public static final String QUEUE = "fairshare-logs-queue";
    public static final String ROUTING_KEY = "logs";

    @Bean
    public Declarables logDeclarables() {
        DirectExchange exchange = new DirectExchange(EXCHANGE, true, false);   // direct, durable
        Queue queue = new Queue(QUEUE, true);                                  // durable
        Binding binding = BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY);
        return new Declarables(exchange, queue, binding);
    }

    /** RabbitAdmin, ki zgornje deklaracije pošlje v RabbitMQ (uporablja ga LogPublisher ob zagonu). */
    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }
}
