package backend.spring.melinkbackend.payment.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import backend.spring.melinkbackend.payment.domain.Subscription;
import backend.spring.melinkbackend.payment.mapper.PaymentMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 결제/구독 도메인 1차 동작 확인용 테스트.
 * 로컬 MySQL(melink 스키마)에 sql/01_schema_1228.sql, sql/05_migrate_to_v3_schema_1228.sql을 먼저 실행해둬야 돌아간다.
 * @Transactional 덕분에 테스트가 끝나면 insert한 데이터는 자동으로 롤백되어 DB에 남지 않는다.
 */
@SpringBootTest
@Transactional
class PaymentServiceTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentMapper paymentMapper;

    @Test
    void 유료_구독중인_회원은_isPremiumMember가_true다() {
        // given: memberId=1001인 회원이 유료 구독 중이라고 가정하고 구독 데이터를 직접 넣어본다
        Long memberId = 1001L;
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
