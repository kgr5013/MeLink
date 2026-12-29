package backend.spring.melinkbackend.member.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Member {
    private String language;
    private Long memberId;
    private String email;
    private String nickname;
    private String passwordHash;
    private String role;
    private String status;
    private boolean emailVerified;
}
