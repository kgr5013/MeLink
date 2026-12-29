package backend.spring.melinkbackend.member.security;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.member.dto.AuthRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GoogleIdentity {
    private static final String NONCE = "google.login.nonce";
    private static final long LIFETIME_SECONDS = 600;
    private static final Set<String> ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");
    private final JwtDecoder decoder;

    @Value("${google.client-id:}")
    private String clientId;

    private record Challenge(String value, Instant expires) {}

    public String clientId() {
        return clientId;
    }

    public String start(HttpServletRequest request) {
        String nonce = UUID.randomUUID().toString();
        request.getSession().setAttribute(NONCE, new Challenge(nonce, Instant.now().plusSeconds(LIFETIME_SECONDS)));
        return nonce;
    }

    public String verifiedEmail(HttpServletRequest request, String credential) {
        HttpSession session = request.getSession(false);
        if (clientId.isBlank() || session == null || !(session.getAttribute(NONCE) instanceof Challenge challenge)
                || !challenge.expires().isAfter(Instant.now())) {
            throw invalid();
        }
        try {
            var jwt = decoder.decode(credential);
            String email = AuthRequest.normalize(jwt.getClaimAsString("email"));
            String issuer = jwt.getClaimAsString("iss");
            String party = jwt.getClaimAsString("azp");
            if (issuer == null || !ISSUERS.contains(issuer) || jwt.getAudience() == null
                    || !jwt.getAudience().contains(clientId) || (party != null && !clientId.equals(party))
                    || jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(Instant.now())
                    || jwt.getSubject() == null || jwt.getSubject().isBlank()
                    || !challenge.value().equals(jwt.getClaimAsString("nonce"))
                    || !Boolean.TRUE.equals(jwt.getClaim("email_verified"))
                    || email == null || !email.matches("[^@\\s]+@gmail\\.com")) {
                throw invalid();
            }
            return email;
        } catch (JwtException | IllegalArgumentException ex) {
            throw invalid();
        }
    }

    public void finish(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(NONCE);
        }
    }

    private BusinessException invalid() {
        return new BusinessException(ErrorCode.UNAUTHORIZED, "인증된 Gmail 계정으로 다시 로그인하세요.");
    }
}
