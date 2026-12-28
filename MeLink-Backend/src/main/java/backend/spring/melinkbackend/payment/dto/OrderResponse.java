package backend.spring.melinkbackend.payment.dto;


public record OrderResponse(
        String customerKey,
        String orderId,
        int amount,
        String orderName
) {
}
