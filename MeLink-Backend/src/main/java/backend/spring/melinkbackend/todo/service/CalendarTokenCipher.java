package backend.spring.melinkbackend.todo.service;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Component;

// 구글 토큰 암호화 (AES-256 GCM). DB에는 암호화한 값만 저장한다 (REQ-NF-001).
// TODO(암호화 담당): common/crypto에 공용 암호화 클래스가 생기면 그쪽으로 바꾸기
@Component
public class CalendarTokenCipher {

    private static final String SALT = HexFormat.of().formatHex("melink-calendar".getBytes(StandardCharsets.UTF_8));

    private final TextEncryptor encryptor;

    // 키가 비어 있어도 서버는 켜지고, 캘린더 연결만 막는다.
    public CalendarTokenCipher(@Value("${google.calendar.token-key:}") String tokenKey) {
        this.encryptor = tokenKey.isBlank() ? null : Encryptors.delux(tokenKey, SALT);
    }

    public boolean isConfigured() {
        return encryptor != null;
    }

    public String encrypt(String token) {
        return encryptor.encrypt(token);
    }

    public String decrypt(String encryptedToken) {
        return encryptor.decrypt(encryptedToken);
    }
}
