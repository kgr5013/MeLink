package backend.spring.melinkbackend.payment.dto;

import backend.spring.melinkbackend.payment.domain.Payment;
import java.time.LocalDateTime;

// 결제 이력 1건 (WBS-PAYMENT-012)
public record PaymentHistoryResponse(
        Long paymentId,
        String orderId,
        int amount,
        String status,          // PENDING, SUCCESS, FAILED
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
                payment.getFailReason(),
                payment.getCreatedAt()
        );
    }
}
