package backend.spring.melinkbackend.member.dto;

import jakarta.validation.constraints.*;
import java.util.Locale;

public final class AuthRequest {
    private AuthRequest() {}

    public enum Purpose { SIGNUP, RESET, FIND_ID }

    public record Address(@NotBlank @Email @Size(max = 255)
                          @Pattern(regexp = "[^@\\s]+@gmail\\.com", message = "Gmail 주소를 입력하세요.") String email,
                          @NotNull Purpose purpose) {
        public Address {
            email = normalize(email);
        }
    }

    public record Credentials(@NotBlank @Size(max = 255) String email,
                              @NotBlank @Size(max = 72) String password,
                              Boolean remember) {}

    public record Registration(@NotBlank @Size(max = 255) String email,
                               @NotBlank @Size(max = 50) String nickname,
                               @NotBlank @Size(min = 8, max = 72) String password,
                               @NotBlank String confirm,
                               @NotBlank @Pattern(regexp = "[0-9]{6}") String code,
                               @AssertTrue(message = "필수 약관에 동의하세요.") boolean agreed,
                               Boolean notifications) {}

    public record Reset(@NotBlank @Size(max = 255) String email,
                        @NotBlank @Pattern(regexp = "[0-9]{6}") String code,
                        @NotBlank @Size(min = 8, max = 72) String password,
                        @NotBlank String confirm) {}

    public record Check(@NotBlank @Size(max = 50) String nickname) {}

    public static String normalize(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
