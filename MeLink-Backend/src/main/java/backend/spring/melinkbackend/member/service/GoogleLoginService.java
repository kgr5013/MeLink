package backend.spring.melinkbackend.member.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.member.dto.GoogleLoginDto;
import backend.spring.melinkbackend.member.mapper.MemberMapper;
import backend.spring.melinkbackend.member.service.TokenService.Tokens;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleLoginService {
    private final MemberMapper mapper;
    private final MemberService members;
    private final TokenService tokens;

    @Transactional
    public Optional<Tokens> login(String verifiedEmail, GoogleLoginDto input) {
        var member = mapper.lockMember(verifiedEmail);
        boolean remember = Boolean.TRUE.equals(input.remember());
        if (member != null) {
            if (!member.isEmailVerified()) {
                log.warn("인증되지 않은 계정의 구글 로그인 차단. memberId={}", member.getMemberId());
                throw new BusinessException(ErrorCode.FORBIDDEN, "이용이 제한되었거나 인증되지 않은 계정입니다.");
            }
            return Optional.of(tokens.login(member, remember));
        }
        if (input.nickname() == null) {
            return Optional.empty();
        }
        if (input.nickname().isBlank() || !Boolean.TRUE.equals(input.terms()) || !Boolean.TRUE.equals(input.privacy())) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "닉네임과 필수 약관 동의를 확인하세요.");
        }
        return Optional.of(members.registerGoogle(verifiedEmail, input.nickname().strip(), remember));
    }
}
