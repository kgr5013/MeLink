package backend.spring.melinkbackend.notice.domain;

import lombok.*;

import java.time.LocalDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Getter@Setter
@ToString
public class  Schools {

    private Long schoolId;
    private String schoolCode;
    private String officeCode;
    private String schoolName;
    private String schoolType;
    private String address;
    private String regionCode;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    // 현재 팔로워 중 가장 먼저 팔로우한 시각 (school_follows에서 조회)
    private LocalDateTime firstFollowedAt;

}
