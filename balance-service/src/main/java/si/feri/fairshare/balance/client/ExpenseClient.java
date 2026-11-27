package si.feri.fairshare.balance.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import si.feri.fairshare.balance.dto.BalanceDtos.ExpenseDto;
import si.feri.fairshare.balance.exception.ApiException;

import java.util.Arrays;
import java.util.List;

/** Odjemalec za Expense Service: GET /expenses?groupId= */
@Component
public class ExpenseClient {

    private final RestClient restClient;

    public ExpenseClient(RestClient.Builder builder,
                         @Value("${services.expense.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);   // ms
        factory.setReadTimeout(5000);
        this.restClient = builder.baseUrl(baseUrl).requestFactory(factory).build();
    }

    public List<ExpenseDto> getExpenses(String groupId) {
        try {
            ExpenseDto[] expenses = restClient.get()
                    .uri("/expenses?groupId={groupId}", groupId)
                    .retrieve()
                    .body(ExpenseDto[].class);
            return expenses == null ? List.of() : Arrays.asList(expenses);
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
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Expense Service ni dosegljiv: " + ex.getMessage());
        }
    }
}
