package backend.spring.melinkbackend.member.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.member.dto.AuthRequest.Address;
import backend.spring.melinkbackend.member.dto.AuthRequest.Purpose;
import backend.spring.melinkbackend.member.mapper.MemberMapper;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static backend.spring.melinkbackend.common.exception.ErrorCode.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationService {
    private final MemberMapper mapper;
    private final JavaMailSender mail;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();

    @Value("${spring.mail.username:}")
    private String sender;

    @Transactional
    public void send(Address request) {
        String email = request.email();
        Purpose purpose = request.purpose();
        if (purpose == Purpose.FIND_ID) {
            throw new BusinessException(INVALID_REQUEST);
        }
        boolean exists = mapper.byEmail(email) != null;
        if (purpose == Purpose.SIGNUP && exists) {
            throw new BusinessException(DUPLICATED, "이미 가입된 이메일입니다.");
        }
        if (purpose == Purpose.RESET && !exists) {
            return;
        }
        deliver(email, purpose);
    }

    @Transactional
    public void sendIdCode(String nickname) {
        String email = mapper.verifiedEmailByNickname(nickname.strip());
        if (email != null) {
            deliver(email, Purpose.FIND_ID);
        }
    }

    @Transactional(noRollbackFor = InvalidCode.class)
    public String recoverEmail(String nickname, String code) {
        String email = mapper.verifiedEmailByNickname(nickname.strip());
        try {
            if (email != null) {
                verify(email, Purpose.FIND_ID, code);
                return email;
            }
        } catch (InvalidCode ignored) {
            // 가입 여부와 관계없이 같은 사유를 안내한다.
        }
        throw new InvalidCode("닉네임과 인증 코드를 확인하거나 코드를 다시 요청하세요.");
    }

    private void deliver(String email, Purpose purpose) {
        var previous = mapper.latest(email, purpose.name());
        if (previous != null && previous.created().plusMinutes(1).isAfter(LocalDateTime.now())) {
            if (purpose != Purpose.SIGNUP) {
                return;
            }
            throw new BusinessException(INVALID_REQUEST, "1분 후에 다시 요청하세요.");
        }
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        // 시도 횟수와 해시만 저장한다. 재발송 시 마지막 행만 유효하다.
        mapper.saveCode(email, purpose.name(), "0:" + encoder.encode(code), LocalDateTime.now().plusMinutes(5));
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("MeLink <" + sender + ">");
        message.setTo(email);
        String title = switch (purpose) {
            case SIGNUP -> "회원가입";
            case RESET -> "비밀번호 재설정";
            case FIND_ID -> "아이디 찾기";
        };
        message.setSubject("[MẹLink] " + title + " 인증");
        message.setText("인증 코드 " + code + " (5분간 유효)\n본인이 요청하지 않았다면 무시하세요.");
        mail.send(message);
        log.info("인증 메일 발송 완료. purpose={}", purpose);
    }

    public static class InvalidCode extends BusinessException {
        InvalidCode(String message) {
            super(INVALID_REQUEST, message);
        }
    }

    // 호출자의 가입·재설정 트랜잭션에서 잠금을 유지하고 실패 횟수는 커밋한다.
    void verify(String email, Purpose purpose, String code) {
        var row = mapper.latest(email, purpose.name());
        if (row == null || row.code() == null || !row.expires().isAfter(LocalDateTime.now())) {
            throw new InvalidCode("인증 코드가 만료되었거나 사용할 수 없습니다. 다시 요청하세요.");
        }
        String[] stored = row.code().split(":", 2);
        if (stored.length != 2 || !stored[0].matches("[0-4]")) {
            throw new InvalidCode("인증 코드를 다시 요청하세요.");
        }
        if (!encoder.matches(code, stored[1])) {
            mapper.failedAttempt(row.id(), (Integer.parseInt(stored[0]) + 1) + ":" + stored[1]);
            log.warn("인증 코드 불일치. purpose={}, 실패 횟수={}", purpose, Integer.parseInt(stored[0]) + 1);
            throw new InvalidCode("인증 코드가 일치하지 않습니다.");
        }
        mapper.consume(row.id());
    }
}
