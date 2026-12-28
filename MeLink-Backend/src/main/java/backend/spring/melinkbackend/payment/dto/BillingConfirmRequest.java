package backend.spring.melinkbackend.payment.dto;


public record BillingConfirmRequest(
        String authKey,
        String customerKey,
        String orderId
) {
}
