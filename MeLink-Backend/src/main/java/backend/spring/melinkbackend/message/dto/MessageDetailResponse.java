package backend.spring.melinkbackend.message.dto;

import java.util.List;

// 쪽지함 오른쪽 대화 화면. messages는 오래된 순이고, hasMore가 true면 더 예전 쪽지가 있다.
public record MessageDetailResponse(
        MessageConversationResponse conversation,
        List<MessageItemResponse> messages,
        boolean hasMore
) {
}