package backend.spring.melinkbackend.alarm.dto;

import java.util.List;

// 알림함 화면 응답
public record AlarmPageResponse(
        List<AlarmResponse> items,      // 알림 목록 (한 페이지)
        List<AlarmResponse> pinned,     // 안 읽은 마감 알림 (상단 고정)
        boolean hasNext,                // 다음 페이지 여부
        int unreadCount                 // 안 읽은 알림 수
) {}