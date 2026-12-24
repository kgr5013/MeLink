package backend.spring.melinkbackend.member.service;

import backend.spring.melinkbackend.member.dto.AuthRequest.*;
import backend.spring.melinkbackend.member.service.TokenService.Tokens;

public interface MemberService {
    boolean available(String nickname);
    Tokens signup(Registration request);
    Tokens registerGoogle(String verifiedEmail, String nickname, boolean remember);
    Tokens login(Credentials request);
    void reset(Reset request);
    String getLanguage(long memberId);
    void updateLanguage(long memberId, String language);
}
