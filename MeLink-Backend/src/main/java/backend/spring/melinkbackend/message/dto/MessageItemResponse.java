package backend.spring.melinkbackend.message.dto;

import java.time.LocalDateTime;

// 대화 속 쪽지 한 개. mine이 true면 내가 보낸 쪽지, isRead가 true면 받은 사람이 읽은 쪽지
public record MessageItemResponse(
        Long messageId,
        String content,
        boolean mine,
        boolean isRead,
        LocalDateTime createdAt
) {
}