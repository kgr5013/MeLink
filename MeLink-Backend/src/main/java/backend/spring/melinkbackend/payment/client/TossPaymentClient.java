package backend.spring.melinkbackend.payment.client;

import backend.spring.melinkbackend.payment.dto.TossBillingKeyResponse;
import backend.spring.melinkbackend.payment.dto.TossErrorResponse;
import backend.spring.melinkbackend.payment.dto.TossPaymentResponse;
import backend.spring.melinkbackend.payment.exception.TossApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;


@Component
public class TossPaymentClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String authorizationHeader;

    public TossPaymentClient(ObjectMapper objectMapper,
                              @Value("${toss.api.base-url}") String baseUrl,
                              @Value("${toss.secret-key}") String secretKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;

        String credentials = secretKey + ":";
        this.authorizationHeader = "Basic " + Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }


    public TossBillingKeyResponse issueBillingKey(String authKey, String customerKey) {
        return restClient.post()
                .uri("/v1/billing/authorizations/issue")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("authKey", authKey, "customerKey", customerKey))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw toTossApiException(res.getBody().readAllBytes());
                })
                .body(TossBillingKeyResponse.class);
    }


    public TossPaymentResponse approveBillingPayment(String billingKey, String customerKey,
                                                      int amount, String orderId, String orderName) {
        return restClient.post()
                .uri("/v1/billing/{billingKey}", billingKey)
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "customerKey", customerKey,
                        "amount", amount,
                        "orderId", orderId,
                        "orderName", orderName
                ))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw toTossApiException(res.getBody().readAllBytes());
                })
                .body(TossPaymentResponse.class);
    }


    private TossApiException toTossApiException(byte[] body) {
        try {
            TossErrorResponse error = objectMapper.readValue(body, TossErrorResponse.class);
            return new TossApiException(error.code(), error.message());
        } catch (Exception e) {
            return new TossApiException("UNKNOWN", "토스 API 호출 중 오류가 발생했습니다.");
        }
    }
}
