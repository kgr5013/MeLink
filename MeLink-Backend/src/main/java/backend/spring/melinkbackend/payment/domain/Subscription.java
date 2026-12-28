package backend.spring.melinkbackend.payment.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

// subscriptions 테이블과 1:1
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {

    public static final String PLAN_FREE = "FREE";
    public static final String PLAN_PAID = "PAID";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_CANCELLED = "CANCELLED";
    public static final String STATUS_EXPIRED = "EXPIRED";

    private Long subscriptionId;
    private Long memberId;
    private Long billingKeyId;
    private String planType;      // FREE, PAID
    private String status;        // ACTIVE, CANCELLED, EXPIRED
    private LocalDateTime startedAt;
    private LocalDateTime nextBillingAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 유료 구독 시작 (ID·일시는 DB가 채움)
    public static Subscription startPaid(Long memberId, Long billingKeyId, LocalDateTime startedAt, LocalDateTime nextBillingAt) {
        return new Subscription(null, memberId, billingKeyId, PLAN_PAID, STATUS_ACTIVE, startedAt, nextBillingAt, null, null, null);
    }

    public boolean isPaidActive() {
        return PLAN_PAID.equals(planType) && STATUS_ACTIVE.equals(status);
    }
}
