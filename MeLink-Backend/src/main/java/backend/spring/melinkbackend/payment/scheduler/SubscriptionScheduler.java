package backend.spring.melinkbackend.payment.scheduler;

import backend.spring.melinkbackend.payment.domain.Subscription;
import backend.spring.melinkbackend.payment.service.PaymentService;
import backend.spring.melinkbackend.school.service.SchoolFollowService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SubscriptionScheduler {

    private final PaymentService paymentService;
    private final SchoolFollowService schoolFollowService;

    @Scheduled(cron = "0 0 3 * * *")
    public void processDueSubscriptions() {
        List<Subscription> due = paymentService.findDueSubscriptions();
        if (due.isEmpty()) {
            return;
        }
        log.info("결제일 도래 구독 {}건 처리 시작", due.size());

        for (Subscription subscription : due) {
            try {
                boolean expired;
                if (subscription.getCancelledAt() != null) {
                    paymentService.expireCancelledSubscription(subscription);
                    expired = true;
                } else {
                    expired = paymentService.chargeSubscription(subscription);
                }

                if (expired) {
                    schoolFollowService.keepOnlyRepresentative(subscription.getMemberId());
                }
            } catch (Exception e) {
                log.error("구독 처리 중 오류. subscriptionId={}", subscription.getSubscriptionId(), e);
            }
        }
    }
}
