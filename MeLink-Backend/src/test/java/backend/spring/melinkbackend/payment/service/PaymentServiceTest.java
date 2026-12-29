package backend.spring.melinkbackend.payment.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import backend.spring.melinkbackend.payment.domain.Subscription;
import backend.spring.melinkbackend.payment.mapper.PaymentMapper;
import java.time.LocalDateTime;
import backend.spring.melinkbackend.support.DbTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 결제/구독 도메인 1차 동작 확인용 테스트.
 * 로컬 MySQL(melink 스키마)에 sql/01_schema_1229_v5.sql을 먼저 실행해둬야 돌아간다.
 * @Transactional 덕분에 테스트가 끝나면 insert한 데이터는 자동으로 롤백되어 DB에 남지 않는다.
 */
class PaymentServiceTest extends DbTestSupport {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentMapper paymentMapper;

    @Test
    void 유료_구독중인_회원은_isPremiumMember가_true다() {
        // given: 회원을 하나 만들고 유료 구독 데이터를 직접 넣어본다
        Long memberId = insertMember("premium-check");
        Long planId = paymentMapper.findPremiumPlanId();
        Subscription subscription = Subscription.startPaid(memberId, planId, LocalDateTime.now(), LocalDateTime.now().plusMonths(1));
        paymentMapper.insertSubscription(subscription);

        // when
        boolean result = paymentService.isPremiumMember(memberId);

        // then
        assertTrue(result);
    }

    @Test
    void 구독이_없는_회원은_isPremiumMember가_false다() {
        // given: 구독 데이터를 아예 넣지 않은 회원
        Long memberId = 9999L;

        // when
        boolean result = paymentService.isPremiumMember(memberId);

        // then
        assertFalse(result);
    }
}
