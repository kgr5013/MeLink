package backend.spring.melinkbackend.alarm.dto;

// 알림 수신 설정 변경 요청
public record AlarmSettingRequest(
        Boolean emailEnabled
) {}