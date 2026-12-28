package backend.spring.melinkbackend.payment.mapper;

import backend.spring.melinkbackend.payment.domain.Payment;
import backend.spring.melinkbackend.payment.domain.PaymentMethod;
import backend.spring.melinkbackend.payment.domain.Subscription;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PaymentMapper {

    Long findPremiumPlanId();

    void upsertPaymentMethod(PaymentMethod paymentMethod);

    PaymentMethod findActivePaymentMethodByMemberId(@Param("memberId") Long memberId);

    void insertSubscription(Subscription subscription);

    Subscription findActiveSubscriptionByMemberId(@Param("memberId") Long memberId);

    Subscription findLatestSubscriptionByMemberId(@Param("memberId") Long memberId);

    List<Subscription> findDueSubscriptions(@Param("now") LocalDateTime now);

    int updateSubscriptionPeriod(@Param("subscriptionId") Long subscriptionId,
                                  @Param("endDate") LocalDateTime endDate,
                                  @Param("nextPaymentAt") LocalDateTime nextPaymentAt);

    int updateSubscriptionStatus(@Param("subscriptionId") Long subscriptionId, @Param("status") String status);

    int updateFailedPaymentCount(@Param("subscriptionId") Long subscriptionId, @Param("failedPaymentCount") int failedPaymentCount);

    int cancelSubscription(@Param("subscriptionId") Long subscriptionId, @Param("canceledAt") LocalDateTime canceledAt);

    void insertPayment(Payment payment);

    int updatePaymentResult(@Param("paymentId") Long paymentId, @Param("paymentKey") String paymentKey,
                            @Param("status") String status, @Param("approvedAt") LocalDateTime approvedAt,
                            @Param("failureReason") String failureReason);

    List<Payment> findPaymentsByMemberId(@Param("memberId") Long memberId);

    boolean isPremiumMember(@Param("memberId") Long memberId);
}
