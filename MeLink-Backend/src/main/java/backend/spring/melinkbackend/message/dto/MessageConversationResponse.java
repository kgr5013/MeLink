package backend.spring.melinkbackend.message.dto;

import java.time.LocalDateTime;

// 쪽지함 왼쪽 목록 한 줄: 상대 회원 한 명과 주고받은 쪽지 묶음
public record MessageConversationResponse(
        Long partnerId,
        String partnerNickname,
        Long schoolId,          // 마지막 쪽지의 학교 (답장할 때 사용)
        String schoolName,
        String lastContent,     // 마지막 쪽지 앞부분
        LocalDateTime lastCreatedAt,
        int unreadCount
) {
}