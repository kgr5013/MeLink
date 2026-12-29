package backend.spring.melinkbackend.payment.dto;

import backend.spring.melinkbackend.payment.domain.CardCompany;
import backend.spring.melinkbackend.payment.domain.PaymentMethod;
import backend.spring.melinkbackend.payment.domain.Subscription;
import java.time.LocalDateTime;

public record SubscriptionStatusResponse(
        boolean subscribed,
        String planType,
        String status,
        LocalDateTime startedAt,
        LocalDateTime nextBillingAt,
        LocalDateTime cancelledAt,
        String cardCompany,
        String cardNumberMasked
) {
    public static SubscriptionStatusResponse free() {
        return new SubscriptionStatusResponse(false, "FREE", null, null, null, null, null, null);
    }

    public static SubscriptionStatusResponse from(Subscription subscription, PaymentMethod paymentMethod) {
        return new SubscriptionStatusResponse(
                subscription.isPaidActive(),
                "PAID",
                subscription.getStatus(),
                subscription.getStartDate(),
                subscription.getNextPaymentAt(),
                subscription.getCanceledAt(),
                paymentMethod != null ? CardCompany.nameOf(paymentMethod.getCardCompany()) : null,
                paymentMethod != null ? paymentMethod.getCardNumberMasked() : null
        );
    }
}
