package backend.spring.melinkbackend.post.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 글자 수 제한은 정책 확정 전 임시값
public record PostCreateRequest(
        @NotNull Long schoolId,
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 5000) String content
) {
}