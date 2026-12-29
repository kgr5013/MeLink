package backend.spring.melinkbackend.alarm.dto;

// 알림 수신 설정 응답
public record AlarmSettingResponse(
        boolean emailEnabled
) {}