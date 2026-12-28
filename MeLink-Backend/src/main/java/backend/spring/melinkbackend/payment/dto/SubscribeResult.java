package backend.spring.melinkbackend.payment.dto;

public record SubscribeResult(
        boolean success,
        Long subscriptionId,
        String message
) {
}
