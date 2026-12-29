package backend.spring.melinkbackend.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.spring.melinkbackend.alarm.service.AlarmNotifyService;
import backend.spring.melinkbackend.common.util.AesEncryptor;
import backend.spring.melinkbackend.payment.client.TossPaymentClient;
import backend.spring.melinkbackend.payment.domain.CardCompany;
import backend.spring.melinkbackend.payment.domain.Subscription;
import backend.spring.melinkbackend.payment.dto.TossPaymentResponse;
import backend.spring.melinkbackend.payment.exception.TossApiException;
import backend.spring.melinkbackend.payment.mapper.PaymentMapper;
import backend.spring.melinkbackend.support.DbTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class PaymentAlarmDbTest extends DbTestSupport {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentMapper paymentMapper;

    @Autowired
    private AesEncryptor aesEncryptor;

    // 실제 결제와 알림 발송은 하지 않는다.
    @MockitoBean
    private TossPaymentClient tossPaymentClient;

    @MockitoBean
    private AlarmNotifyService alarmNotifyService;

    private Long memberId;
    private Subscription subscription;

    @BeforeEach
    void setUp() {
        memberId = insertMember("pay-alarm");
        makePremium(memberId);
        insert("INSERT INTO payment_methods (member_id, customer_key, billing_key, is_active) VALUES (?, ?, ?, TRUE)",
                memberId, "test-customer-" + memberId, aesEncryptor.encrypt("billing"));
        subscription = paymentMapper.findActiveSubscriptionByMemberId(memberId);
    }

    @Test
    @DisplayName("정기결제가 성공하면 결제 완료 알림을 보낸다")
    void approved() {
        TossPaymentResponse response = Mockito.mock(TossPaymentResponse.class);
        given(response.approvedAt()).willReturn("2026-12-29T03:00:00+09:00");
        given(response.paymentKey()).willReturn("test-key");
        given(tossPaymentClient.approveBillingPayment(anyString(), anyString(), anyInt(), anyString(), anyString()))
                .willReturn(response);

        paymentService.chargeSubscription(subscription);

        verify(alarmNotifyService).notifyPaymentApproved(eq(memberId), any(), eq(4500));
    }

    @Test
    @DisplayName("정기결제가 실패하면 결제 실패 알림을 보낸다")
    void failed() {
        TossApiException failure = Mockito.mock(TossApiException.class);
        given(failure.getMessage()).willReturn("한도 초과");
        given(tossPaymentClient.approveBillingPayment(anyString(), anyString(), anyInt(), anyString(), anyString()))
                .willThrow(failure);

        paymentService.chargeSubscription(subscription);

        verify(alarmNotifyService).notifyPaymentFailed(eq(memberId), any());
    }

    @Test
    @DisplayName("구독을 해지하면 해지 알림을 보낸다")
    void canceled() {
        paymentService.cancelSubscription(memberId);

        verify(alarmNotifyService).notifySubscriptionCanceled(
                memberId, subscription.getSubscriptionId(), subscription.getEndDate());
    }

    @Test
    @DisplayName("정기결제가 3번 연속 실패하면 구독 만료 알림을 보낸다")
    void expiredAfterFailures() {
        TossApiException failure = Mockito.mock(TossApiException.class);
        given(failure.getMessage()).willReturn("한도 초과");
        given(tossPaymentClient.approveBillingPayment(anyString(), anyString(), anyInt(), anyString(), anyString()))
                .willThrow(failure);

        for (int i = 0; i < 3; i++) {
            verify(alarmNotifyService, never()).notifySubscriptionExpired(any(), any());
            paymentService.chargeSubscription(paymentMapper.findActiveSubscriptionByMemberId(memberId));
        }

        verify(alarmNotifyService).notifySubscriptionExpired(memberId, subscription.getSubscriptionId());
    }

    @Test
    @DisplayName("해지한 구독의 기간이 끝나면 만료 알림을 보낸다")
    void expiredAfterCancel() {
        paymentService.expireCancelledSubscription(subscription);

        verify(alarmNotifyService).notifySubscriptionExpired(memberId, subscription.getSubscriptionId());
    }

    @Test
    @DisplayName("카드사 코드는 이름으로 바꾸고 모르는 코드는 그대로 둔다")
    void cardName() {
        assertThat(CardCompany.nameOf("61")).isEqualTo("현대");
        assertThat(CardCompany.nameOf("ZZ")).isEqualTo("ZZ");
        assertThat(CardCompany.nameOf(null)).isNull();
    }
}
