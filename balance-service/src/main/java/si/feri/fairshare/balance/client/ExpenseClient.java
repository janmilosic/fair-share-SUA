package si.feri.fairshare.balance.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import si.feri.fairshare.balance.dto.BalanceDtos.ExpenseDto;
import si.feri.fairshare.balance.exception.ApiException;
import si.feri.fairshare.balance.logging.CorrelationIdInterceptor;
import si.feri.fairshare.balance.security.TokenForwardingInterceptor;

import java.util.Arrays;
import java.util.List;

/**
 * Odjemalec za Expense Service: GET /expenses?groupId=
 * Pri vsakem klicu posreduje JWT žeton trenutnega uporabnika (Expense Service ga zahteva).
 */
@Component
public class ExpenseClient {

    private final RestClient restClient;

    public ExpenseClient(RestClient.Builder builder,
                         @Value("${services.expense.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);   // ms
        factory.setReadTimeout(5000);
        this.restClient = builder
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .requestInterceptor(new TokenForwardingInterceptor())   // doda "Authorization: Bearer <žeton>"
                .requestInterceptor(new CorrelationIdInterceptor())     // doda "X-Correlation-ID"
                .build();
    }

    public List<ExpenseDto> getExpenses(String groupId) {
        try {
            ExpenseDto[] expenses = restClient.get()
                    .uri("/expenses?groupId={groupId}", groupId)
                    .retrieve()
                    .body(ExpenseDto[].class);
            return expenses == null ? List.of() : Arrays.asList(expenses);
        } catch (HttpClientErrorException.Unauthorized ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Seja je potekla, prijavi se znova");
        } catch (HttpClientErrorException.Forbidden ex) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Nisi član te skupine");
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Expense Service ni dosegljiv: " + ex.getMessage());
        }
    }

    /** GET /expenses/groups?userId= : skupine, v katerih ima uporabnik stroške. */
    public List<String> getGroupIdsOfUser(String userId) {
        try {
            String[] groupIds = restClient.get()
                    .uri("/expenses/groups?userId={userId}", userId)
                    .retrieve()
                    .body(String[].class);
            return groupIds == null ? List.of() : Arrays.asList(groupIds);
        } catch (HttpClientErrorException.Unauthorized ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Seja je potekla, prijavi se znova");
        } catch (HttpClientErrorException.Forbidden ex) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Dostop zavrnjen");
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Expense Service ni dosegljiv: " + ex.getMessage());
        }
    }
}