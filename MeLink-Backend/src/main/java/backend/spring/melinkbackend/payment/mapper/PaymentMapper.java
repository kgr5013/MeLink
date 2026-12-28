package backend.spring.melinkbackend.payment.mapper;

import backend.spring.melinkbackend.payment.domain.BillingKey;
import backend.spring.melinkbackend.payment.domain.Payment;
import backend.spring.melinkbackend.payment.domain.Subscription;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PaymentMapper {

    void insertBillingKey(BillingKey billingKey);

    BillingKey findActiveBillingKeyByMemberId(@Param("memberId") Long memberId);

    void insertSubscription(Subscription subscription);

    Subscription findActiveSubscriptionByMemberId(@Param("memberId") Long memberId);

    // 상태 상관없이(해지·만료 포함) 가장 최근 구독 1건. 구독 관리 화면 조회용 (WBS-PAYMENT-012)
    Subscription findLatestSubscriptionByMemberId(@Param("memberId") Long memberId);

    List<Subscription> findDueSubscriptions(@Param("now") LocalDateTime now);

    int updateNextBillingAt(@Param("subscriptionId") Long subscriptionId,
                            @Param("nextBillingAt") LocalDateTime nextBillingAt);

    int updateSubscriptionStatus(@Param("subscriptionId") Long subscriptionId, @Param("status") String status);

    // 회원이 직접 해지할 때: 상태를 CANCELLED로 바꾸고 해지 시각을 남긴다 (WBS-PAYMENT-012)
    int cancelSubscription(@Param("subscriptionId") Long subscriptionId, @Param("cancelledAt") LocalDateTime cancelledAt);

    void insertPayment(Payment payment);

    int updatePaymentResult(@Param("paymentId") Long paymentId, @Param("paymentKey") String paymentKey,
                            @Param("status") String status, @Param("approvedAt") LocalDateTime approvedAt,
                            @Param("failReason") String failReason);

    // 결제 이력 조회 (최신순). WBS-PAYMENT-012
    List<Payment> findPaymentsByMemberId(@Param("memberId") Long memberId);

    boolean isPremiumMember(@Param("memberId") Long memberId);
}
