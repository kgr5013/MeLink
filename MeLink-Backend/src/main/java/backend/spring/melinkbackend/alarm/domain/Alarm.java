package backend.spring.melinkbackend.alarm.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// notifications 테이블 한 줄
@Getter
@Setter
@NoArgsConstructor
public class Alarm {
    private Long notificationId;
    private Long memberId;
    private String notificationType;
    private String title;
    private String content;
    private String relatedType;
    private Long relatedId;
    private Boolean isRead;
    private Boolean emailSent;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;
}