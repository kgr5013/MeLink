package backend.spring.melinkbackend.payment.dto;

import backend.spring.melinkbackend.payment.domain.BillingKey;
import backend.spring.melinkbackend.payment.domain.Subscription;
import java.time.LocalDateTime;

// 구독 관리 화면에 보여줄 현재 구독 상태 (WBS-PAYMENT-012)
public record SubscriptionStatusResponse(
        boolean subscribed,         // 지금 유료 구독이 활성 상태인지
        String planType,
        String status,
        LocalDateTime startedAt,
        LocalDateTime nextBillingAt,
        LocalDateTime cancelledAt,
        String cardCompany,
        String cardNumberMasked
) {
    // 구독 이력이 아예 없는 회원 (무료 회원)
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
