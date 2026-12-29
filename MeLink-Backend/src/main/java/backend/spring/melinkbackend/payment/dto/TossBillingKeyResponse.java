package backend.spring.melinkbackend.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TossBillingKeyResponse(
        String billingKey,
        String customerKey,
        Card card
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Card(
            String issuerCode,
            String number
    ) {
    }
}
