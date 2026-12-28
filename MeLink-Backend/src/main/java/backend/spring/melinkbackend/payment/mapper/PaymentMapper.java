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

    Subscription findLatestSubscriptionByMemberId(@Param("memberId") Long memberId);

    List<Subscription> findDueSubscriptions(@Param("now") LocalDateTime now);

    int updateNextBillingAt(@Param("subscriptionId") Long subscriptionId,
                            @Param("nextBillingAt") LocalDateTime nextBillingAt);

    int updateSubscriptionStatus(@Param("subscriptionId") Long subscriptionId, @Param("status") String status);

    int updateFailedPaymentCount(@Param("subscriptionId") Long subscriptionId, @Param("failedPaymentCount") int failedPaymentCount);

    int cancelSubscription(@Param("subscriptionId") Long subscriptionId, @Param("cancelledAt") LocalDateTime cancelledAt);

    void insertPayment(Payment payment);

    int updatePaymentResult(@Param("paymentId") Long paymentId, @Param("paymentKey") String paymentKey,
                            @Param("status") String status, @Param("approvedAt") LocalDateTime approvedAt,
                            @Param("failReason") String failReason);

    List<Payment> findPaymentsByMemberId(@Param("memberId") Long memberId);

    boolean isPremiumMember(@Param("memberId") Long memberId);
}
