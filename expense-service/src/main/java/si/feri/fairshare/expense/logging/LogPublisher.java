package si.feri.fairshare.expense.logging;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Zapiše log v konzolo (oblika iz navodil) in ga pošlje v RabbitMQ kot JSON (persistent).
 *
 * Pošiljanje teče v ozadju (ena nit), da zahtevek ne čaka na RabbitMQ.
 * Če RabbitMQ ni dosegljiv, storitev deluje naprej in log ostane samo v konzoli;
 * nov poskus povezave je čez RETRY_MS, da se ne čaka na timeout pri vsakem zahtevku.
 */
@Component
public class LogPublisher {

    /** Logger "fairshare" izpiše samo sporočilo (vzorec v logback-spring.xml). */
    private static final Logger CONSOLE = LoggerFactory.getLogger("fairshare");
    private static final Logger LOG = LoggerFactory.getLogger(LogPublisher.class);

    private static final DateTimeFormatter CONSOLE_TS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss,SSS").withZone(ZoneOffset.UTC);
    private static final long RETRY_MS = 10_000;

    private final RabbitTemplate rabbitTemplate;
    private final RabbitAdmin rabbitAdmin;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "log-publisher");
        t.setDaemon(true);
        return t;
    });

    private volatile long retryAfter = 0;

    public LogPublisher(RabbitTemplate rabbitTemplate, RabbitAdmin rabbitAdmin, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.rabbitAdmin = rabbitAdmin;
        this.objectMapper = objectMapper;
    }

    /** Ob zagonu takoj deklariramo exchange, queue in binding (če RabbitMQ teče). */
    @EventListener(ApplicationReadyEvent.class)
    public void declareOnStartup() {
        executor.submit(() -> {
            try {
                rabbitAdmin.initialize();
                LOG.info("RabbitMQ: exchange '{}' in queue '{}' sta pripravljena",
                        RabbitLogConfig.EXCHANGE, RabbitLogConfig.QUEUE);
            } catch (Exception ex) {
                rabbitUnavailable(ex);
            }
        });
    }

    /** En log = ena vrstica v konzoli + eno sporočilo v RabbitMQ. */
    public void log(Map<String, Object> entry) {
        CONSOLE.info("{} {} {} Correlation: {} [{}] - <* {} *>",
                CONSOLE_TS.format(Instant.parse(entry.get("timestamp").toString())),
                entry.get("level"), entry.get("url"), entry.get("correlationId"),
                entry.get("service"), entry.get("message"));
        executor.submit(() -> send(entry));
    }

    private void send(Map<String, Object> entry) {
        if (System.currentTimeMillis() < retryAfter) {
            return;   // RabbitMQ pred kratkim ni deloval -> samo konzola
        }
        try {
            MessageProperties props = new MessageProperties();
            props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            props.setContentEncoding(StandardCharsets.UTF_8.name());
            props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            byte[] body = objectMapper.writeValueAsBytes(entry);
            rabbitTemplate.send(RabbitLogConfig.EXCHANGE, RabbitLogConfig.ROUTING_KEY, new Message(body, props));
        } catch (Exception ex) {
            rabbitUnavailable(ex);
        }
    }

    private void rabbitUnavailable(Exception ex) {
        retryAfter = System.currentTimeMillis() + RETRY_MS;
        LOG.warn("RabbitMQ ni dosegljiv ({}), logi samo v konzolo", ex.getMessage());
    }

    /** Ob ustavitvi počakamo, da se pošljejo še zadnji logi. */
    @PreDestroy
    public void shutdown() throws InterruptedException {
        executor.shutdown();
        executor.awaitTermination(3, TimeUnit.SECONDS);
    }
}
