package backend.spring.melinkbackend.alarm.dto;

import backend.spring.melinkbackend.alarm.domain.Alarm;

import java.time.LocalDateTime;

// 알림 1개 응답
public record AlarmResponse(
        Long notificationId,
        String notificationType,
        String title,
        String content,
        String relatedType,
        Long relatedId,
        boolean read,
        LocalDateTime createdAt
) {
    public static AlarmResponse from(Alarm alarm) {
        return new AlarmResponse(
                alarm.getNotificationId(),
                alarm.getNotificationType(),
                alarm.getTitle(),
                alarm.getContent(),
                alarm.getRelatedType(),
                alarm.getRelatedId(),
                Boolean.TRUE.equals(alarm.getIsRead()),
                alarm.getCreatedAt());
    }
}