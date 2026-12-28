package backend.spring.melinkbackend.payment.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_EXPIRED = "EXPIRED";

    private Long subscriptionId;
    private Long memberId;
    private Long planId;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String status;
    private LocalDateTime nextPaymentAt;
    private int failedPaymentCount;
    private LocalDateTime canceledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static Subscription startPaid(Long memberId, Long planId, LocalDateTime startDate, LocalDateTime endDate) {
        return new Subscription(null, memberId, planId, startDate, endDate, STATUS_ACTIVE, endDate, 0, null, null, null);
    }

    // subscriptions 테이블에는 FREE 요금제 구독은 저장하지 않는다(유료 시작할 때만 행이 생김).
    // 그래서 "지금 유료 이용중"인지는 status==ACTIVE && end_date가 아직 안 지났는지로 판단한다.
    // (School/Todo/Feed 등 다른 도메인의 isPremiumMember 쿼리도 같은 기준으로 판단한다.)
    public boolean isPaidActive() {
        return STATUS_ACTIVE.equals(status) && endDate != null && endDate.isAfter(LocalDateTime.now());
    }
}
