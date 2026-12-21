package backend.spring.melinkbackend.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoogleLoginDto(@NotBlank @Size(max = 8192) String credential,
                             @Size(max = 50) String nickname,
                             Boolean terms, Boolean privacy, Boolean remember) {
    @Override
    public String toString() {
        return "GoogleLoginDto[redacted]";
    }
}
