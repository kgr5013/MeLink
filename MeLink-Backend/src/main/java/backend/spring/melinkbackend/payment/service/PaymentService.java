package backend.spring.melinkbackend.payment.service;

import backend.spring.melinkbackend.alarm.service.AlarmNotifyService;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.common.util.AesEncryptor;
import backend.spring.melinkbackend.payment.client.TossPaymentClient;
import backend.spring.melinkbackend.payment.domain.Payment;
import backend.spring.melinkbackend.payment.domain.PaymentMethod;
import backend.spring.melinkbackend.payment.domain.Subscription;
import backend.spring.melinkbackend.payment.dto.BillingConfirmRequest;
import backend.spring.melinkbackend.payment.dto.OrderResponse;
import backend.spring.melinkbackend.payment.dto.PaymentHistoryResponse;
import backend.spring.melinkbackend.payment.dto.SubscribeResult;
import backend.spring.melinkbackend.payment.dto.SubscriptionStatusResponse;
import backend.spring.melinkbackend.payment.dto.TossBillingKeyResponse;
import backend.spring.melinkbackend.payment.dto.TossPaymentResponse;
import backend.spring.melinkbackend.payment.exception.TossApiException;
import backend.spring.melinkbackend.payment.mapper.PaymentMapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final int PAID_PLAN_MONTHLY_PRICE = 4500;
    private static final String ORDER_NAME = "MeLink 유료 구독";
    private static final int MAX_PAYMENT_RETRY = 3;

    private final PaymentMapper paymentMapper;
    private final TossPaymentClient tossPaymentClient;
    private final AesEncryptor aesEncryptor;
    private final AlarmNotifyService alarmNotifyService;

    @Transactional(readOnly = true)
    public boolean isPremiumMember(Long memberId) {
        return paymentMapper.isPremiumMember(memberId);
    }

    @Transactional(readOnly = true)
    public OrderResponse createOrder(Long memberId) {
        Subscription existing = paymentMapper.findActiveSubscriptionByMemberId(memberId);
        if (existing != null && existing.isPaidActive()) {
            throw new BusinessException(ErrorCode.ALREADY_SUBSCRIBED);
        }

        String customerKey = buildCustomerKey(memberId);
        String orderId = "ORDER-" + UUID.randomUUID();
        return new OrderResponse(customerKey, orderId, PAID_PLAN_MONTHLY_PRICE, ORDER_NAME);
    }

    @Transactional
    public SubscribeResult confirmBillingAndSubscribe(Long memberId, BillingConfirmRequest request) {
        String expectedCustomerKey = buildCustomerKey(memberId);
        if (!expectedCustomerKey.equals(request.customerKey())) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "customerKey가 일치하지 않습니다.");
        }

        Subscription existing = paymentMapper.findActiveSubscriptionByMemberId(memberId);
        if (existing != null && existing.isPaidActive()) {
            throw new BusinessException(ErrorCode.ALREADY_SUBSCRIBED);
        }

        TossBillingKeyResponse billing;
        try {
            billing = tossPaymentClient.issueBillingKey(request.authKey(), request.customerKey());
        } catch (TossApiException e) {
            log.warn("빌링키 발급 실패. memberId={}, tossCode={}, message={}", memberId, e.getTossCode(), e.getMessage());
            return new SubscribeResult(false, null, "카드 등록 실패: " + e.getMessage());
        }

        String encryptedBillingKey = aesEncryptor.encrypt(billing.billingKey());
        String cardIssuerCode = billing.card() != null ? billing.card().issuerCode() : null;
        String cardNumberMasked = billing.card() != null ? billing.card().number() : null;

        PaymentMethod paymentMethod = PaymentMethod.register(
                memberId, request.customerKey(), encryptedBillingKey, cardIssuerCode, cardNumberMasked);
        paymentMapper.upsertPaymentMethod(paymentMethod);

        Long planId = paymentMapper.findPremiumPlanId();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime endDate = now.plusMonths(1);
        Subscription subscription = Subscription.startPaid(memberId, planId, now, endDate);
        paymentMapper.insertSubscription(subscription);

        Payment payment = Payment.ready(memberId, planId, subscription.getSubscriptionId(), paymentMethod.getPaymentMethodId(),
                request.orderId(), PAID_PLAN_MONTHLY_PRICE, Payment.TYPE_SUBSCRIBE);
        paymentMapper.insertPayment(payment);

        try {
            TossPaymentResponse result = tossPaymentClient.approveBillingPayment(
                    billing.billingKey(), request.customerKey(), PAID_PLAN_MONTHLY_PRICE, request.orderId(), ORDER_NAME);

            LocalDateTime approvedAt = LocalDateTime.parse(result.approvedAt(), DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            paymentMapper.updatePaymentResult(payment.getPaymentId(), result.paymentKey(), Payment.STATUS_SUCCESS, approvedAt, null);

            alarmNotifyService.notifyPaymentApproved(memberId, payment.getPaymentId(), PAID_PLAN_MONTHLY_PRICE);

            log.info("구독 시작. memberId={}, subscriptionId={}, paymentId={}",
                    memberId, subscription.getSubscriptionId(), payment.getPaymentId());
            return new SubscribeResult(true, subscription.getSubscriptionId(), "구독이 시작되었습니다.");
        } catch (TossApiException e) {
            log.warn("첫 결제 승인 실패. memberId={}, tossCode={}, message={}", memberId, e.getTossCode(), e.getMessage());
            paymentMapper.updatePaymentResult(payment.getPaymentId(), null, Payment.STATUS_FAILED, null, e.getMessage());
            paymentMapper.updateSubscriptionStatus(subscription.getSubscriptionId(), Subscription.STATUS_EXPIRED);
            alarmNotifyService.notifyPaymentFailed(memberId, payment.getPaymentId());

            return new SubscribeResult(false, null, "결제 실패: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public SubscriptionStatusResponse getStatus(Long memberId) {
        Subscription subscription = paymentMapper.findLatestSubscriptionByMemberId(memberId);
        if (subscription == null) {
            return SubscriptionStatusResponse.free();
        }
        PaymentMethod paymentMethod = subscription.isPaidActive()
                ? paymentMapper.findActivePaymentMethodByMemberId(memberId)
                : null;
        return SubscriptionStatusResponse.from(subscription, paymentMethod);
    }

    @Transactional
    public void cancelSubscription(Long memberId) {
        Subscription subscription = paymentMapper.findActiveSubscriptionByMemberId(memberId);
        if (subscription == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "해지할 구독이 없습니다.");
        }
        if (subscription.getCanceledAt() != null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "이미 해지 신청된 구독입니다.");
        }
        paymentMapper.cancelSubscription(subscription.getSubscriptionId(), LocalDateTime.now());
        log.info("구독 해지 신청. memberId={}, subscriptionId={}", memberId, subscription.getSubscriptionId());
        alarmNotifyService.notifySubscriptionCanceled(
                memberId, subscription.getSubscriptionId(), subscription.getEndDate());
    }

    @Transactional(readOnly = true)
    public List<PaymentHistoryResponse> getPaymentHistory(Long memberId) {
        return paymentMapper.findPaymentsByMemberId(memberId).stream()
                .map(PaymentHistoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Subscription> findDueSubscriptions() {
        return paymentMapper.findDueSubscriptions(LocalDateTime.now());
    }

    @Transactional
    public boolean chargeSubscription(Subscription subscription) {
        PaymentMethod paymentMethod = paymentMapper.findActivePaymentMethodByMemberId(subscription.getMemberId());
        if (paymentMethod == null) {
            log.warn("정기결제 대상인데 활성 결제 수단이 없음. subscriptionId={}", subscription.getSubscriptionId());
            paymentMapper.updateSubscriptionStatus(subscription.getSubscriptionId(), Subscription.STATUS_EXPIRED);
            alarmNotifyService.notifySubscriptionExpired(
                    subscription.getMemberId(), subscription.getSubscriptionId());
            return true;
        }

        String orderId = "ORDER-" + UUID.randomUUID();
        Payment payment = Payment.ready(subscription.getMemberId(), subscription.getPlanId(), subscription.getSubscriptionId(),
                paymentMethod.getPaymentMethodId(), orderId, PAID_PLAN_MONTHLY_PRICE, Payment.TYPE_RECURRING);
        paymentMapper.insertPayment(payment);

        String customerKey = buildCustomerKey(subscription.getMemberId());
        String decryptedBillingKey = aesEncryptor.decrypt(paymentMethod.getBillingKey());

        try {
            TossPaymentResponse result = tossPaymentClient.approveBillingPayment(
                    decryptedBillingKey, customerKey, PAID_PLAN_MONTHLY_PRICE, orderId, ORDER_NAME);

            LocalDateTime approvedAt = LocalDateTime.parse(result.approvedAt(), DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            paymentMapper.updatePaymentResult(payment.getPaymentId(), result.paymentKey(), Payment.STATUS_SUCCESS, approvedAt, null);
            paymentMapper.updateFailedPaymentCount(subscription.getSubscriptionId(), 0);

            LocalDateTime newEndDate = subscription.getEndDate().plusMonths(1);
            paymentMapper.updateSubscriptionPeriod(subscription.getSubscriptionId(), newEndDate, newEndDate);
            log.info("정기결제 성공. subscriptionId={}, paymentId={}", subscription.getSubscriptionId(), payment.getPaymentId());
            alarmNotifyService.notifyPaymentApproved(
                    subscription.getMemberId(), payment.getPaymentId(), PAID_PLAN_MONTHLY_PRICE);
            return false;
        } catch (TossApiException e) {
            int failedCount = subscription.getFailedPaymentCount() + 1;
            log.warn("정기결제 실패({}/{}번째). subscriptionId={}, tossCode={}, message={}",
                    failedCount, MAX_PAYMENT_RETRY, subscription.getSubscriptionId(), e.getTossCode(), e.getMessage());
            paymentMapper.updatePaymentResult(payment.getPaymentId(), null, Payment.STATUS_FAILED, null, e.getMessage());
            paymentMapper.updateFailedPaymentCount(subscription.getSubscriptionId(), failedCount);
            alarmNotifyService.notifyPaymentFailed(subscription.getMemberId(), payment.getPaymentId());

            if (failedCount >= MAX_PAYMENT_RETRY) {
                paymentMapper.updateSubscriptionStatus(subscription.getSubscriptionId(), Subscription.STATUS_EXPIRED);
                alarmNotifyService.notifySubscriptionExpired(
                        subscription.getMemberId(), subscription.getSubscriptionId());
                return true;
            }
            // 3회 미만이면 바로 만료시키지 않고, 재시도하는 동안에도 유료 혜택이 유지되도록 하루만 유예 연장한다.
            // (다른 도메인들은 end_date > NOW() 기준으로 유료 여부를 판단하기 때문에, 연장을 안 하면
            //  재시도 중인데도 바로 무료 회원 취급을 받아버린다.)
            LocalDateTime graceEndDate = subscription.getEndDate().plusDays(1);
            paymentMapper.updateSubscriptionPeriod(subscription.getSubscriptionId(), graceEndDate, graceEndDate);
            return false;
        }
    }

    @Transactional
    public void expireCancelledSubscription(Subscription subscription) {
        paymentMapper.updateSubscriptionStatus(subscription.getSubscriptionId(), Subscription.STATUS_EXPIRED);
        log.info("해지한 구독 만료 처리. subscriptionId={}", subscription.getSubscriptionId());
        alarmNotifyService.notifySubscriptionExpired(
                subscription.getMemberId(), subscription.getSubscriptionId());
    }

    private String buildCustomerKey(Long memberId) {
        return UUID.nameUUIDFromBytes(("melink-member-" + memberId).getBytes(StandardCharsets.UTF_8)).toString();
    }
}
