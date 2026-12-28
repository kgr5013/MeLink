package backend.spring.melinkbackend.payment.dto;

import backend.spring.melinkbackend.payment.domain.BillingKey;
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
        return new SubscriptionStatusResponse(false, Subscription.PLAN_FREE, null, null, null, null, null, null);
    }

    public static SubscriptionStatusResponse from(Subscription subscription, BillingKey billingKey) {
        return new SubscriptionStatusResponse(
                subscription.isPaidActive(),
                subscription.getPlanType(),
                subscription.getStatus(),
                subscription.getStartedAt(),
                subscription.getNextBillingAt(),
                subscription.getCancelledAt(),
                billingKey != null ? billingKey.getCardCompany() : null,
                billingKey != null ? billingKey.getCardNumberMasked() : null
        );
    }
}
