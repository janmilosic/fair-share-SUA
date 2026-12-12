package si.feri.fairshare.expense.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import si.feri.fairshare.expense.exception.ApiException;
import si.feri.fairshare.expense.logging.CorrelationIdInterceptor;
import si.feri.fairshare.expense.security.TokenForwardingInterceptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Odjemalec za Group Service (Simeon).
 * Kliče GET /groups/{id}/members, da preveri, ali so plačnik in udeleženci člani skupine.
 * Pri vsakem klicu posreduje JWT žeton trenutnega uporabnika (Group Service ga zahteva).
 */
@Component
public class GroupClient {

    private final RestClient restClient;
    private final boolean enabled;

    public GroupClient(RestClient.Builder builder,
                       @Value("${services.group.url}") String baseUrl,
                       @Value("${services.group.enabled}") boolean enabled) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);   // ms - da ne čakamo predolgo, če storitev ne deluje
        factory.setReadTimeout(3000);
        this.restClient = builder
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .requestInterceptor(new TokenForwardingInterceptor())   // doda "Authorization: Bearer <žeton>"
                .requestInterceptor(new CorrelationIdInterceptor())     // doda "X-Correlation-ID"
                .build();
        this.enabled = enabled;
    }

    /**
     * Vrne ID-je članov skupine.
     * Optional.empty() pomeni, da je klicanje Group Service izklopljeno (GROUP_SERVICE_ENABLED=false).
     */
    public Optional<List<String>> getMembers(String groupId) {
        if (!enabled) {
            return Optional.empty();
        }
        try {
            JsonNode body = restClient.get()
                    .uri("/groups/{id}/members", groupId)
                    .retrieve()
                    .body(JsonNode.class);
            return Optional.of(parseMembers(body));
        } catch (HttpClientErrorException.NotFound ex) {
            throw ApiException.notFound("Skupina " + groupId + " ne obstaja");
        } catch (HttpClientErrorException.Unauthorized ex) {
            // žeton je potekel ali je neveljaven -> 401 naprej, da frontend pokaže toast
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Seja je potekla, prijavi se znova");
        } catch (HttpClientErrorException.Forbidden ex) {
            // uporabnik ni član skupine
            throw new ApiException(HttpStatus.FORBIDDEN, "Nisi član te skupine");
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Group Service ni dosegljiv: " + ex.getMessage());
        }
    }

    /**
     * Sprejme več možnih oblik odgovora, da deluje ne glede na to, kako Simeon vrne člane:
     * ["1","2"], [1,2], [{"userId":1}, ...], [{"id":1}, ...] ali {"members":[...]}.
     */
    private List<String> parseMembers(JsonNode node) {
        List<String> result = new ArrayList<>();
        if (node == null) {
            return result;
        }
        if (node.isObject() && node.has("members")) {
            return parseMembers(node.get("members"));
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (item.isValueNode()) {
                    result.add(item.asText());
                } else if (item.has("userId")) {
                    result.add(item.get("userId").asText());
                } else if (item.has("user_id")) {
                    result.add(item.get("user_id").asText());
                } else if (item.has("id")) {
                    result.add(item.get("id").asText());
                }
            }
        }
        return result;
    }
}