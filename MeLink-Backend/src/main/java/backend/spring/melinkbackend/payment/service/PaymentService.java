package backend.spring.melinkbackend.payment.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.common.util.AesEncryptor;
import backend.spring.melinkbackend.payment.client.TossPaymentClient;
import backend.spring.melinkbackend.payment.domain.BillingKey;
import backend.spring.melinkbackend.payment.domain.Payment;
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

    // TODO: WBS-PAYMENT-015 (요금제 공식 정의) 끝나면 이 값 실제 가격으로 교체
    private static final int PAID_PLAN_MONTHLY_PRICE = 9900;
    private static final String ORDER_NAME = "MeLink 유료 구독";

    private final PaymentMapper paymentMapper;
    private final TossPaymentClient tossPaymentClient;
    private final AesEncryptor aesEncryptor;

    @Transactional(readOnly = true)
    public boolean isPremiumMember(Long memberId) {
        return paymentMapper.isPremiumMember(memberId);
    }

    // WBS-PAYMENT-002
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

    // WBS-PAYMENT-004·005·007·008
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

        // 빌링키 발급 단계에서 실패하는 경우: 아직 아무것도 DB에 안 쓴 상태라
        // 그냥 실패 결과를 돌려주면 된다 (롤백할 것도 없음, 카드 등록 자체가 안 된 것)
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

        BillingKey billingKey = BillingKey.register(memberId, encryptedBillingKey, cardIssuerCode, cardNumberMasked);
        paymentMapper.insertBillingKey(billingKey);

        LocalDateTime now = LocalDateTime.now();
        Subscription subscription = Subscription.startPaid(memberId, billingKey.getBillingKeyId(), now, now.plusMonths(1));
        paymentMapper.insertSubscription(subscription);

        Payment payment = Payment.ready(subscription.getSubscriptionId(), request.orderId(), PAID_PLAN_MONTHLY_PRICE);
        paymentMapper.insertPayment(payment);

        try {
            TossPaymentResponse result = tossPaymentClient.approveBillingPayment(
                    billing.billingKey(), request.customerKey(), PAID_PLAN_MONTHLY_PRICE, request.orderId(), ORDER_NAME);

            LocalDateTime approvedAt = LocalDateTime.parse(result.approvedAt(), DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            paymentMapper.updatePaymentResult(payment.getPaymentId(), result.paymentKey(), Payment.STATUS_SUCCESS, approvedAt, null);

            return new SubscribeResult(true, subscription.getSubscriptionId(), "구독이 시작되었습니다.");
        } catch (TossApiException e) {
            log.warn("첫 결제 승인 실패. memberId={}, tossCode={}, message={}", memberId, e.getTossCode(), e.getMessage());
            paymentMapper.updatePaymentResult(payment.getPaymentId(), null, Payment.STATUS_FAILED, null, e.getMessage());
            paymentMapper.updateSubscriptionStatus(subscription.getSubscriptionId(), Subscription.STATUS_CANCELLED);

            // 여기서 예외를 다시 던지지 않는 이유는 위 두 업데이트(실패 기록)가 롤백되면 안 되기 때문.
            // billing_keys row는 그대로 둬서, 재시도할 때 카드를 다시 등록 안 해도 되게 한다.
            return new SubscribeResult(false, null, "결제 실패: " + e.getMessage());
        }
    }

    // WBS-PAYMENT-012: 구독 관리 화면에 보여줄 현재 상태
    @Transactional(readOnly = true)
    public SubscriptionStatusResponse getStatus(Long memberId) {
        Subscription subscription = paymentMapper.findLatestSubscriptionByMemberId(memberId);
        if (subscription == null) {
            return SubscriptionStatusResponse.free();
        }
        BillingKey billingKey = subscription.isPaidActive()
                ? paymentMapper.findActiveBillingKeyByMemberId(memberId)
                : null;
        return SubscriptionStatusResponse.from(subscription, billingKey);
    }

    // WBS-PAYMENT-012: 구독 해지. 해지해도 바로 유료 혜택이 끊기는 게 아니라
    // 이미 낸 돈만큼(다음 결제일까지)은 계속 이용 가능하고, 그 이후부터 끊긴다
    // (알림 문구 "{0}까지 프리미엄 기능을 이용할 수 있어요"와 동일한 정책).
    // 실제로 유료 권한을 회수하는 건 만료 스케줄러(WBS-PAYMENT-010, 아직 미구현)의 몫.
    @Transactional
    public void cancelSubscription(Long memberId) {
        Subscription subscription = paymentMapper.findActiveSubscriptionByMemberId(memberId);
        if (subscription == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "해지할 구독이 없습니다.");
        }
        if (subscription.getCancelledAt() != null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "이미 해지 신청된 구독입니다.");
        }
        paymentMapper.cancelSubscription(subscription.getSubscriptionId(), LocalDateTime.now());
    }

    // WBS-PAYMENT-012: 결제 이력 조회
    @Transactional(readOnly = true)
    public List<PaymentHistoryResponse> getPaymentHistory(Long memberId) {
        return paymentMapper.findPaymentsByMemberId(memberId).stream()
                .map(PaymentHistoryResponse::from)
                .toList();
    }

    private String buildCustomerKey(Long memberId) {
        return UUID.nameUUIDFromBytes(("melink-member-" + memberId).getBytes(StandardCharsets.UTF_8)).toString();
    }
}
