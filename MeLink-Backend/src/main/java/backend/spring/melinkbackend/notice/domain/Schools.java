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

}
