package backend.spring.melinkbackend.payment.dto;

import backend.spring.melinkbackend.payment.domain.Payment;
import java.time.LocalDateTime;

public record PaymentHistoryResponse(
        Long paymentId,
        String orderId,
        int amount,
        String status,
        LocalDateTime approvedAt,
        String failReason,
        LocalDateTime createdAt
) {
    public static PaymentHistoryResponse from(Payment payment) {
        return new PaymentHistoryResponse(
                payment.getPaymentId(),
                payment.getOrderId(),
                payment.getAmount(),
                payment.getStatus(),
                payment.getApprovedAt(),
                payment.getFailureReason(),
                payment.getRequestedAt()
        );
    }
}
