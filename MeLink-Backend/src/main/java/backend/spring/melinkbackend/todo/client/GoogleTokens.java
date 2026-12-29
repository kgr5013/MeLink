package backend.spring.melinkbackend.todo.client;

import java.time.LocalDateTime;

// 구글이 준 토큰. 갱신 응답에는 refreshToken이 없을 수 있다.
public record GoogleTokens(String accessToken, String refreshToken, LocalDateTime expiresAt, String scope) {

    @Override
    public String toString() {
        return "GoogleTokens[redacted]";
    }
}
