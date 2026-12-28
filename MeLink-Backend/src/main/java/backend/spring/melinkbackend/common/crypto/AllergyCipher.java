package backend.spring.melinkbackend.common.crypto;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Component;

@Component
public class AllergyCipher {
    private static final String VERSION = "v1:";
    private static final String SALT = HexFormat.of().formatHex("melink-allergy-v1".getBytes(StandardCharsets.UTF_8));
    private final TextEncryptor cipher;

    public AllergyCipher(@Value("${app.allergy-key:}") String dedicated,
                         @Value("${app.encryption-key:}") String common) {
        String key = dedicated.isBlank() ? common : dedicated;
        cipher = key.strip().length() >= 32 ? Encryptors.delux(key, SALT) : null;
    }

    public boolean configured() {
        return cipher != null;
    }

    public String encrypt(long memberId, List<Integer> numbers) {
        if (!configured()) throw unavailable();
        String csv = numbers.stream().map(String::valueOf).collect(Collectors.joining(","));
        return VERSION + cipher.encrypt(memberId + ":" + csv);
    }

    public List<Integer> decrypt(long memberId, String value) {
        if (value == null || value.isBlank()) return List.of();
        if (!configured() || !value.startsWith(VERSION)) throw unavailable();
        try {
            String plain = cipher.decrypt(value.substring(VERSION.length()));
            String owner = memberId + ":";
            if (!plain.startsWith(owner)) throw unavailable();
            return Arrays.stream(plain.substring(owner.length()).split(",")).map(Integer::valueOf).toList();
        } catch (RuntimeException e) {
            // 복호화 오류를 알레르기 미등록으로 취급하거나 원문을 로그에 남기지 않는다.
            throw unavailable();
        }
    }

    private BusinessException unavailable() {
        return new BusinessException(ErrorCode.INTERNAL_ERROR, "알레르기 정보를 처리할 수 없습니다.");
    }
}
