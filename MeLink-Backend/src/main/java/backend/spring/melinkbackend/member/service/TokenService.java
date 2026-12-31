package backend.spring.melinkbackend.member.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.member.entity.Member;
import backend.spring.melinkbackend.member.mapper.MemberMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.SecretKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TokenService {
    public record Tokens(String access, String refresh, boolean remember, String language) {
        @Override
        public String toString() {
            return "Tokens[redacted]";
        }
    }

    private final MemberMapper mapper;
    private final SecretKey key;
    private final long accessMillis;
    private final long refreshMillis;

    public TokenService(MemberMapper mapper, @Value("${jwt.secret}") String secret,
                        @Value("${jwt.access-expiration}") long accessMillis,
                        @Value("${jwt.refresh-expiration}") long refreshMillis) {
        this.mapper = mapper;
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessMillis = accessMillis;
        this.refreshMillis = refreshMillis;
    }

    Tokens login(Member member, boolean remember) {
        if ("SUSPENDED".equals(member.getStatus())) {
            log.warn("정지된 계정의 로그인 차단. memberId={}", member.getMemberId());
            String reason = mapper.suspensionReason(member.getMemberId());
            throw new BusinessException(ErrorCode.FORBIDDEN,
                    reason == null ? "이용이 정지된 계정입니다." : "이용 정지 사유: " + reason);
        }
        if (!"ACTIVE".equals(member.getStatus())) {
            log.warn("이용이 제한된 계정의 로그인 차단. memberId={}, status={}", member.getMemberId(), member.getStatus());
            throw new BusinessException(ErrorCode.FORBIDDEN, "이용이 제한된 계정입니다.");
        }
        Tokens issued = issue(member, remember);
        log.info("로그인 성공. memberId={}", member.getMemberId());
        return issued;
    }

    Tokens issue(Member member, boolean remember) {
        long id = member.getMemberId();
        Instant until = Instant.now().plusMillis(refreshMillis);
        String refresh = Jwts.builder().subject(Long.toString(id)).id(UUID.randomUUID().toString())
                .claim("type", "refresh").claim("remember", remember)
                .expiration(Date.from(until)).signWith(key).compact();
        String digest = digest(refresh);
        mapper.saveToken(id, digest, LocalDateTime.ofInstant(until, ZoneId.systemDefault()));
        return new Tokens(access(id, digest), refresh, remember, member.getLanguage());
    }

    private String access(long id, String digest) {
        return Jwts.builder().subject(Long.toString(id)).id(UUID.randomUUID().toString())
                .claim("type", "access").claim("session", digest)
                .expiration(Date.from(Instant.now().plusMillis(accessMillis))).signWith(key).compact();
    }

    public Member authenticate(String access) {
        Claims claims = parse(access, "access");
        return claims == null ? null : mapper.session(Long.parseLong(claims.getSubject()),
                claims.get("session", String.class));
    }

    public Tokens refresh(String refresh) {
        Claims claims = parse(refresh, "refresh");
        if (claims == null) {
            return null;
        }
        long id = Long.parseLong(claims.getSubject());
        String digest = digest(refresh);
        if (mapper.session(id, digest) == null) {
            return null;
        }
        return new Tokens(access(id, digest), null, Boolean.TRUE.equals(claims.get("remember")), null);
    }

    public void revokeAll(long memberId) {
        mapper.revokeAll(memberId);
    }

    public void logout(String refresh) {
        if (refresh != null) {
            mapper.logout(digest(refresh));
        }
    }

    private Claims parse(String token, String type) {
        if (token == null) {
            return null;
        }
        try {
            Claims claims = Jwts.parser().verifyWith(key).require("type", type).build()
                    .parseSignedClaims(token).getPayload();
            return claims.getExpiration() != null && claims.getSubject() != null
                    && claims.getSubject().matches("[0-9]{1,18}") ? claims : null;
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    private String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
