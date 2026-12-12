package si.feri.fairshare.expense.logging;

import org.slf4j.MDC;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * Pri klicih na druge storitve doda glavo X-Correlation-ID trenutnega zahtevka,
 * da imajo vsi logi enega uporabnikovega dejanja isti ID (enako kot TokenForwardingInterceptor
 * posreduje žeton).
 */
public class CorrelationIdInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        String correlationId = MDC.get(CorrelationLoggingFilter.MDC_KEY);
        if (correlationId != null) {
            request.getHeaders().set(CorrelationLoggingFilter.HEADER, correlationId);
        }
        return execution.execute(request, body);
    }
}
