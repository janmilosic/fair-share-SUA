package si.feri.fairshare.expense.security;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;

/**
 * Pri klicih na druge storitve (Group Service) doda žeton uporabnika,
 * ki je poslal trenutni zahtevek. Brez tega bi Group Service vrnil 401.
 */
public class TokenForwardingInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            Object token = attrs.getRequest().getAttribute(JwtFilter.ATTR_TOKEN);
            if (token != null) {
                request.getHeaders().setBearerAuth(token.toString());
            }
        }
        return execution.execute(request, body);
    }
}