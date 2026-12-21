package backend.spring.melinkbackend.notice.domain;

import lombok.*;

import java.time.LocalDateTime;

@Getter@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class Children {

    private Long childId;
    private Long memberId;
    private Long schoolId;
    private Integer grade;
    private String allergyCodesEnc;
    private LocalDateTime createAt;
    private LocalDateTime updatedAt;

}
