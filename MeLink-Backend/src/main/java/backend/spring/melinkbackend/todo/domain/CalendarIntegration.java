package backend.spring.melinkbackend.todo.domain;

import java.time.LocalDateTime;

// 회원의 구글 캘린더 연결 정보 (calendar_integrations). 토큰은 암호화된 값이다.
public record CalendarIntegration(
        Long integrationId,
        Long memberId,
        String googleAccountEmail,
        String accessToken,
        String refreshToken,
        LocalDateTime tokenExpiresAt,
        boolean syncEnabled
) {
    // 로그에 토큰이 찍히지 않게 한다.
    @Override
    public String toString() {
        return "CalendarIntegration[memberId=" + memberId + ", syncEnabled=" + syncEnabled + "]";
    }
}
