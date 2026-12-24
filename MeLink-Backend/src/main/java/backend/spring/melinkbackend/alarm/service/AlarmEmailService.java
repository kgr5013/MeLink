package backend.spring.melinkbackend.alarm.service;

import backend.spring.melinkbackend.alarm.domain.AlarmType;
import backend.spring.melinkbackend.alarm.dto.AlarmEmailTarget;
import backend.spring.melinkbackend.alarm.dto.AlarmResponse;
import backend.spring.melinkbackend.alarm.mapper.AlarmMapper;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

// 알림 메일 발송 (수신 설정을 켠 회원에게만)
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmEmailService {

    // 메일로도 보내는 알림 유형 (댓글·쪽지는 자주 와서 제외)
    private static final String[] EMAIL_TYPES = {
            AlarmType.DEADLINE, AlarmType.MEAL, AlarmType.LETTER, AlarmType.PAYMENT
    };

    private final AlarmMapper alarmMapper;
    private final TemplateEngine templateEngine;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;   // 메일 설정이 없으면 비어 있음

    @Value("${spring.mail.username:}")
    private String from;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public boolean isEmailType(String notificationType) {
        for (int i = 0; i < EMAIL_TYPES.length; i++) {
            if (EMAIL_TYPES[i].equals(notificationType)) {
                return true;
            }
        }
        return false;
    }

    @Async
    public void sendAlarmEmail(Long memberId, AlarmResponse alarm) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.info("[alarm] 메일 설정이 없어서 알림 메일을 건너뜀 (notificationId={})", alarm.notificationId());
            return;
        }

        AlarmEmailTarget target = alarmMapper.findEmailTarget(memberId);
        if (target == null || !Boolean.TRUE.equals(target.getEmailEnabled())
                || target.getEmail() == null || target.getEmail().isBlank()) {
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            if (!from.isBlank()) {
                helper.setFrom(from);
            }
            helper.setTo(target.getEmail());
            helper.setSubject("[MẹLink] " + alarm.title());
            helper.setText(buildHtml(alarm), true);
            mailSender.send(message);

            alarmMapper.updateEmailSent(alarm.notificationId());
        } catch (MessagingException | MailException e) {
            log.warn("[alarm] 알림 메일 발송 실패 (notificationId={})", alarm.notificationId(), e);
        }
    }

    // templates/alarm/email.html 에 값을 넣어서 메일 본문 만들기
    private String buildHtml(AlarmResponse alarm) {
        Context context = new Context();
        context.setVariable("title", alarm.title());
        context.setVariable("content", alarm.content());
        context.setVariable("link", baseUrl + linkPath(alarm.relatedType(), alarm.relatedId()));
        return templateEngine.process("alarm/email", context);
    }

    // 알림 누르면 갈 화면 (alarm-list.js와 같은 규칙)
    private String linkPath(String relatedType, Long relatedId) {
        if (relatedType == null) {
            return "/notifications";
        }
        switch (relatedType) {
            case "LETTER":
                return relatedId != null ? "/letters/" + relatedId : "/letters";
            case "POST":
                return relatedId != null ? "/posts/" + relatedId : "/feed";
            case "MESSAGE":
                return "/messages";
            case "MEAL":
                return "/meals";
            case "TASK":
                return "/tasks";
            case "SUBSCRIPTION":
                return "/mypage/subscription";
            default:
                return "/notifications";
        }
    }
}