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

    // ===== 빌링키 =====
    void insertBillingKey(BillingKey billingKey);

    BillingKey findActiveBillingKeyByMemberId(@Param("memberId") Long memberId);

    // ===== 구독 =====
    void insertSubscription(Subscription subscription);

    Subscription findActiveSubscriptionByMemberId(@Param("memberId") Long memberId);

    // 정기결제 스케줄러가 "오늘 결제해야 할 구독"을 찾을 때 쓰는 쿼리
    List<Subscription> findDueSubscriptions(@Param("now") LocalDateTime now);

    int updateNextBillingAt(@Param("subscriptionId") Long subscriptionId,
                            @Param("nextBillingAt") LocalDateTime nextBillingAt);

    int updateSubscriptionStatus(@Param("subscriptionId") Long subscriptionId, @Param("status") String status);

    // ===== 결제 내역 =====
    void insertPayment(Payment payment);

    int updatePaymentResult(@Param("paymentId") Long paymentId, @Param("paymentKey") String paymentKey,
                            @Param("status") String status, @Param("approvedAt") LocalDateTime approvedAt,
                            @Param("failReason") String failReason);

    // school 도메인 SchoolMapper의 isPremiumMember TODO를 대체할 메서드. 시그니처를 그대로 맞춤.
    boolean isPremiumMember(@Param("memberId") Long memberId);
}
