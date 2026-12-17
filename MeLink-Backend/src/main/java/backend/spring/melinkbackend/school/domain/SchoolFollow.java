package backend.spring.melinkbackend.school.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

// school_follows 테이블과 1:1
@Getter
@NoArgsConstructor
public class SchoolFollow {

    private Long followId;
    private Long memberId;
    private Long schoolId;
    private Boolean isRepresentative;
    private LocalDateTime followedAt;
}