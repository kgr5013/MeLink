package backend.spring.melinkbackend.member.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.member.dto.AuthRequest.*;
import backend.spring.melinkbackend.member.entity.Member;
import backend.spring.melinkbackend.member.mapper.MemberMapper;
import backend.spring.melinkbackend.member.service.TokenService.Tokens;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.i18n.LocaleContextHolder;

import static backend.spring.melinkbackend.common.exception.ErrorCode.*;
import static backend.spring.melinkbackend.member.dto.AuthRequest.normalize;

@Slf4j
@Service
public class MemberServiceImpl implements MemberService {
    private final MemberMapper mapper;
    private final VerificationService verification;
    private final TokenService tokens;
    private final PasswordEncoder encoder;
    private final String dummyHash;

    public MemberServiceImpl(MemberMapper mapper, VerificationService verification,
                             TokenService tokens, PasswordEncoder encoder) {
        this.mapper = mapper;
        this.verification = verification;
        this.tokens = tokens;
        this.encoder = encoder;
        this.dummyHash = encoder.encode("unused");
    }

    @Override
    @Transactional(readOnly = true)
    public String getLanguage(long memberId){
        return mapper.findLanguage(memberId);
    }

    @Override
    @Transactional
    public void updateLanguage(long memberId, String language){
        if (!"ko".equals(language) && !"vi".equals(language)) {
            throw new BusinessException(INVALID_REQUEST);
        }
        mapper.updateLanguage(memberId, language);
    }

    @Override
    public boolean available(String nickname) {
        return !mapper.nicknameExists(nickname.strip());
    }

    @Override
    @Transactional(noRollbackFor = VerificationService.InvalidCode.class)
    public Tokens signup(Registration request) {
        String email = normalize(request.email());
        checkPassword(request.password(), request.confirm());
        if (!email.endsWith("@gmail.com") || !request.agreed()) {
            throw new BusinessException(INVALID_REQUEST);
        }
        if (!available(request.nickname()) || mapper.byEmail(email) != null) {
            throw new BusinessException(DUPLICATED, "이미 사용 중인 이메일 또는 닉네임입니다.");
        }
        verification.verify(email, Purpose.SIGNUP, request.code());
        return create(email, request.nickname().strip(), request.password(),
                Boolean.TRUE.equals(request.notifications()), false, "EMAIL");
    }

    @Override
    @Transactional
    public Tokens registerGoogle(String verifiedEmail, String nickname, boolean remember) {
        if (!available(nickname)) {
            throw new BusinessException(DUPLICATED, "이미 사용 중인 닉네임입니다.");
        }
        // Google 가입자는 재설정 전까지 사용할 수 있는 일반 비밀번호가 없다.
        return create(verifiedEmail, nickname, java.util.UUID.randomUUID().toString(), false, remember, "GOOGLE");
    }

    private Tokens create(String email, String nickname, String password, boolean notifications, boolean remember,
                          String signupType) {
        Member member = new Member();
        member.setEmail(email);
        member.setNickname(nickname);
        member.setLanguage("vi".equals(LocaleContextHolder.getLocale().getLanguage()) ? "vi" : "ko");
        member.setPasswordHash(encoder.encode(password));
        try {
            mapper.insert(member, notifications);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(DUPLICATED);
        }
        mapper.consent(member.getMemberId());
        log.info("회원가입 완료. memberId={}, 방식={}", member.getMemberId(), signupType);
        return tokens.issue(member, remember);
    }

    @Override
    @Transactional
    public Tokens login(Credentials request) {
        Member member = mapper.lockMember(normalize(request.email()));
        String hash = member == null ? dummyHash : member.getPasswordHash();
        if (tooLong(request.password()) || !encoder.matches(request.password(), hash)
                || member == null || !member.isEmailVerified()) {
            // 이메일과 비밀번호는 남기지 않는다. 없는 계정이면 memberId가 null이다.
            log.warn("로그인 실패. memberId={}", member == null ? null : member.getMemberId());
            throw new BusinessException(UNAUTHORIZED, "이메일 또는 비밀번호를 확인하세요.");
        }
        return tokens.login(member, Boolean.TRUE.equals(request.remember()));
    }

    @Override
    @Transactional(noRollbackFor = VerificationService.InvalidCode.class)
    public void reset(Reset request) {
        checkPassword(request.password(), request.confirm());
        String email = normalize(request.email());
        Member member = mapper.lockMember(email);
        verification.verify(email, Purpose.RESET, request.code());
        if (member == null) {
            throw new BusinessException(INVALID_REQUEST);
        }
        mapper.updatePassword(member.getMemberId(), encoder.encode(request.password()));
        mapper.revokeAll(member.getMemberId());
        log.info("비밀번호 재설정 완료. memberId={}", member.getMemberId());
    }

    private void checkPassword(String password, String confirm) {
        if (!password.equals(confirm) || password.length() < 8 || tooLong(password)) {
            throw new BusinessException(INVALID_REQUEST, "비밀번호는 8자 이상, 72바이트 이하이며 확인 입력과 같아야 합니다.");
        }
    }

    private boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > 72;
    }
}
