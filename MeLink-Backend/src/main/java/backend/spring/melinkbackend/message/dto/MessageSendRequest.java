package backend.spring.melinkbackend.message.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// schoolId: 게시글·댓글이 올라온 학교. 보내는 사람과 받는 사람이 둘 다 팔로우하고 있어야 한다.
public record MessageSendRequest(
        @NotNull Long receiverId,
        @NotNull Long schoolId,
        @NotBlank @Size(max = 1000) String content
) {
}