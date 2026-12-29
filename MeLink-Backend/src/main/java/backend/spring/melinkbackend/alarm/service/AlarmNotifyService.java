package backend.spring.melinkbackend.alarm.service;

import backend.spring.melinkbackend.alarm.domain.AlarmType;
import backend.spring.melinkbackend.alarm.dto.AlarmNoticeInfo;
import backend.spring.melinkbackend.alarm.dto.AlarmRecipient;
import backend.spring.melinkbackend.alarm.mapper.AlarmNotifyMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// 다른 기능(가정통신문·댓글·쪽지·결제)에서 호출해서 알림을 만드는 서비스
// 원래 기능이 커밋된 다음에 만들고, 알림이 실패해도 원래 기능에는 영향 없음
@Slf4j
@Service
public class AlarmNotifyService {

    // 알림 누르면 갈 화면 종류 (alarm-list.js linkOf, AlarmEmailService linkPath와 같은 이름)
    private static final String RELATED_LETTER = "LETTER";
    private static final String RELATED_POST = "POST";
    private static final String RELATED_MESSAGE = "MESSAGE";
    private static final String RELATED_SUBSCRIPTION = "SUBSCRIPTION";

    private static final int PREVIEW_LENGTH = 50;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final AlarmService alarmService;
    private final AlarmNotifyMapper alarmNotifyMapper;
    private final MessageSource messageSource;
    private final TransactionTemplate newTransaction;

    public AlarmNotifyService(AlarmService alarmService,
                              AlarmNotifyMapper alarmNotifyMapper,
                              MessageSource messageSource,
                              PlatformTransactionManager transactionManager) {
        this.alarmService = alarmService;
        this.alarmNotifyMapper = alarmNotifyMapper;
        this.messageSource = messageSource;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // 가정통신문이 회원에게 보이게 됐을 때 (AI 정리 완료 시점에 호출)
    public void notifyNewNotice(Long noticeId) {
        runAfterCommit("notice " + noticeId, () -> {
            AlarmNoticeInfo notice = alarmNotifyMapper.findNoticeInfo(noticeId);
            if (notice == null) {
                return;
            }
            List<AlarmRecipient> followers = alarmNotifyMapper.findSchoolFollowers(notice.getSchoolId());
            for (int i = 0; i < followers.size(); i++) {
                AlarmRecipient recipient = followers.get(i);
                if (recipient.getMemberId().equals(notice.getUploaderId())) {
                    continue;
                }
                Locale locale = localeOf(recipient);
                String content = notice.getTitle();
                if (isVietnamese(locale) && notice.getTitleVi() != null) {
                    content = notice.getTitleVi();
                }
                create(recipient.getMemberId(), AlarmType.LETTER,
                        message("alarm.notify.letter.title", locale),
                        content, RELATED_LETTER, noticeId);
            }
        });
    }

    // 댓글·답글이 달렸을 때 (parentCommentId가 없으면 일반 댓글)
    public void notifyComment(Long postId, Long commentId, Long parentCommentId, Long writerId, String content) {
        runAfterCommit("comment " + commentId, () -> {
            String preview = preview(content);
            List<Long> notified = new ArrayList<>();
            notified.add(writerId);   // 본인에게는 안 보냄

            if (parentCommentId != null) {
                Long parentWriterId = alarmNotifyMapper.findCommentWriterId(parentCommentId);
                if (parentWriterId != null && !notified.contains(parentWriterId)) {
                    sendComment(parentWriterId, "alarm.notify.reply.title", preview, postId);
                    notified.add(parentWriterId);
                }
            }

            Long postWriterId = alarmNotifyMapper.findPostWriterId(postId);
            if (postWriterId != null && !notified.contains(postWriterId)) {
                sendComment(postWriterId, "alarm.notify.comment.title", preview, postId);
            }
        });
    }

    // 쪽지를 받았을 때
    public void notifyMessage(Long messageId, Long senderId, Long receiverId, String content) {
        if (receiverId == null || receiverId.equals(senderId)) {
            return;
        }
        runAfterCommit("message " + messageId, () -> {
            AlarmRecipient recipient = alarmNotifyMapper.findRecipient(receiverId);
            if (recipient == null) {
                return;
            }
            String nickname = alarmNotifyMapper.findNickname(senderId);
            Locale locale = localeOf(recipient);
            create(receiverId, AlarmType.MESSAGE,
                    message("alarm.notify.message.title", locale, nickname == null ? "" : nickname),
                    preview(content), RELATED_MESSAGE, messageId);
        });
    }

    // 결제 성공
    public void notifyPaymentApproved(Long memberId, Long paymentId, int amount) {
        runAfterCommit("payment approved " + paymentId, () -> {
            AlarmRecipient recipient = alarmNotifyMapper.findRecipient(memberId);
            if (recipient == null) {
                return;
            }
            Locale locale = localeOf(recipient);
            String price = NumberFormat.getIntegerInstance(Locale.KOREA).format(amount);
            create(memberId, AlarmType.PAYMENT,
                    message("alarm.notify.payment.approved.title", locale),
                    message("alarm.notify.payment.approved.content", locale, price),
                    RELATED_SUBSCRIPTION, paymentId);
        });
    }

    // 결제 실패
    public void notifyPaymentFailed(Long memberId, Long paymentId) {
        runAfterCommit("payment failed " + paymentId, () -> {
            AlarmRecipient recipient = alarmNotifyMapper.findRecipient(memberId);
            if (recipient == null) {
                return;
            }
            Locale locale = localeOf(recipient);
            create(memberId, AlarmType.PAYMENT,
                    message("alarm.notify.payment.failed.title", locale),
                    message("alarm.notify.payment.failed.content", locale),
                    RELATED_SUBSCRIPTION, paymentId);
        });
    }

    // 구독 만료 (해지 후 기간이 끝났거나 정기결제가 계속 실패한 경우)
    public void notifySubscriptionExpired(Long memberId, Long subscriptionId) {
        runAfterCommit("subscription expired " + subscriptionId, () -> {
            AlarmRecipient recipient = alarmNotifyMapper.findRecipient(memberId);
            if (recipient == null) {
                return;
            }
            Locale locale = localeOf(recipient);
            create(memberId, AlarmType.PAYMENT,
                    message("alarm.notify.subscription.expired.title", locale),
                    message("alarm.notify.subscription.expired.content", locale),
                    RELATED_SUBSCRIPTION, subscriptionId);
        });
    }

    // 구독 해지 (endDate까지는 프리미엄 이용 가능)
    public void notifySubscriptionCanceled(Long memberId, Long subscriptionId, LocalDateTime endDate) {
        runAfterCommit("subscription canceled " + subscriptionId, () -> {
            AlarmRecipient recipient = alarmNotifyMapper.findRecipient(memberId);
            if (recipient == null) {
                return;
            }
            Locale locale = localeOf(recipient);
            String date = endDate == null ? "-" : endDate.format(DATE_FORMAT);
            create(memberId, AlarmType.PAYMENT,
                    message("alarm.notify.subscription.canceled.title", locale),
                    message("alarm.notify.subscription.canceled.content", locale, date),
                    RELATED_SUBSCRIPTION, subscriptionId);
        });
    }

    private void sendComment(Long memberId, String titleKey, String preview, Long postId) {
        AlarmRecipient recipient = alarmNotifyMapper.findRecipient(memberId);
        if (recipient == null) {
            return;
        }
        Locale locale = localeOf(recipient);
        create(memberId, AlarmType.COMMENT, message(titleKey, locale), preview, RELATED_POST, postId);
    }

    // 알림 1개 저장 (새 트랜잭션)
    private void create(Long memberId, String type, String title, String content,
                        String relatedType, Long relatedId) {
        newTransaction.executeWithoutResult(status ->
                alarmService.createAlarm(memberId, type, title, content, relatedType, relatedId));
    }

    // 원래 기능 트랜잭션이 커밋된 다음에 실행 (트랜잭션이 없으면 바로 실행)
    private void runAfterCommit(String label, Runnable task) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            runSafely(label, task);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                runSafely(label, task);
            }
        });
    }

    private void runSafely(String label, Runnable task) {
        try {
            task.run();
        } catch (Exception e) {
            log.warn("[alarm] 알림 생성 실패 ({}): {}", label, e.getMessage());
        }
    }

    private Locale localeOf(AlarmRecipient recipient) {
        if (recipient.getLanguage() != null && recipient.getLanguage().toLowerCase().startsWith("vi")) {
            return Locale.forLanguageTag("vi");
        }
        return Locale.KOREAN;
    }

    private boolean isVietnamese(Locale locale) {
        return "vi".equals(locale.getLanguage());
    }

    private String message(String key, Locale locale, Object... args) {
        return messageSource.getMessage(key, args, key, locale);
    }

    private String preview(String content) {
        if (content == null) {
            return null;
        }
        String text = content.strip();
        if (text.length() <= PREVIEW_LENGTH) {
            return text;
        }
        return text.substring(0, PREVIEW_LENGTH) + "…";
    }
}