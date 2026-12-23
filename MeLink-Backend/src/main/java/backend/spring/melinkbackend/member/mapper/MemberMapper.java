package backend.spring.melinkbackend.member.mapper;

import backend.spring.melinkbackend.member.entity.Member;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMapper {
    record Verification(long id, String code, LocalDateTime expires, LocalDateTime created) {}

    Member byEmail(String email);
    String suspensionReason(long memberId);
    String verifiedEmailByNickname(String nickname);
    Member lockMember(String email);
    boolean nicknameExists(String nickname);
    void insert(@Param("member") Member member, @Param("notifications") boolean notifications);
    void consent(long memberId);
    void updatePassword(long memberId, String hash);
    String findLanguage(long memberId);
    int updateLanguage(long memberId, String language);
    Verification latest(String email, String purpose);
    void saveCode(String email, String purpose, String code, LocalDateTime expires);
    void failedAttempt(long id, String code);
    void consume(long id);
    void saveToken(long memberId, String digest, LocalDateTime expires);
    Member session(long memberId, String digest);
    void logout(String digest);
    void revokeAll(long memberId);
}
