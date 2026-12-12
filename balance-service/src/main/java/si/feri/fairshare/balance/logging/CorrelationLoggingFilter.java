package si.feri.fairshare.balance.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Logiranje zahtevkov s correlation ID-jem (glej LOGGING.md v korenu repozitorija).
 *
 * - vsak zahtevek dobi correlation ID: vzamemo glavo X-Correlation-ID ali ustvarimo nov UUID
 * - ID shranimo v MDC (od tam ga CorrelationIdInterceptor posreduje drugim storitvam)
 *   in ga vrnemo v glavi odgovora
 * - po koncu zahtevka zapišemo EN log: v konzolo in kot JSON v RabbitMQ (LogPublisher)
 *
 * Teče PRED JwtFilter (najvišja prioriteta), da se zabeležijo tudi zavrnjeni zahtevki (401).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationLoggingFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Correlation-ID";
    public static final String MDC_KEY = "correlationId";

    /** Ti klici niso zanimivi za loge (dokumentacija, health). */
    private static final String[] SKIP_PATHS = {
            "/openapi", "/swagger-ui", "/v3/api-docs", "/health", "/actuator", "/favicon.ico"
    };

    private static final DateTimeFormatter ISO_UTC =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    private final LogPublisher publisher;
    private final String serviceName;

    public CorrelationLoggingFilter(LogPublisher publisher,
                                    @Value("${spring.application.name}") String serviceName) {
        this.publisher = publisher;
        this.serviceName = serviceName;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String correlationId = request.getHeader(HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }
        MDC.put(MDC_KEY, correlationId);
        response.setHeader(HEADER, correlationId);   // takoj, preden se odgovor začne pošiljati

        long start = System.nanoTime();
        String error = null;
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException ex) {
            error = ex.getClass().getSimpleName() + ": " + ex.getMessage();
            throw ex;
        } finally {
            try {
                if (!skip(request)) {
                    int status = error != null ? 500 : response.getStatus();
                    publisher.log(buildEntry(request, correlationId, status, start, error));
                }
            } finally {
                MDC.remove(MDC_KEY);
            }
        }
    }

    private Map<String, Object> buildEntry(HttpServletRequest request, String correlationId,
                                           int status, long start, String error) {
        String url = request.getRequestURL().toString();
        if (request.getQueryString() != null) {
            url += "?" + request.getQueryString();
        }

        // obvezna polja (vrstni red kot v LOGGING.md)
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("timestamp", ISO_UTC.format(Instant.now()));   // ISO 8601 v UTC, npr. 2026-12-09T14:03:11.123Z
        entry.put("level", level(status));
        entry.put("service", serviceName);
        entry.put("method", request.getMethod());
        entry.put("url", url);
        entry.put("correlationId", correlationId);
        entry.put("message", "Klic storitve " + request.getMethod() + " " + request.getRequestURI());

        // neobvezna polja
        entry.put("status", status);
        entry.put("durationMs", (System.nanoTime() - start) / 1_000_000);
        Object userId = request.getAttribute("userId");   // nastavi ga JwtFilter (JWT "sub")
        if (userId != null) {
            entry.put("userId", userId.toString());
        }
        if (error != null) {
            entry.put("error", error);
        }
        return entry;
    }

    /** INFO = 2xx/3xx, WARN = 4xx, ERROR = 5xx ali izjema. */
    private static String level(int status) {
        if (status >= 500) return "ERROR";
        if (status >= 400) return "WARN";
        return "INFO";
    }

    private static boolean skip(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;   // CORS preflight
        }
        String path = request.getRequestURI();
        for (String prefix : SKIP_PATHS) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
