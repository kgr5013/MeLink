package backend.spring.melinkbackend.school.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

// schools 테이블과 1:1
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class School {

    private Long schoolId;
    private String schoolCode;
    private String officeCode;
    private String schoolName;
    private String schoolType;
    private String address;
    private String regionCode;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 나이스에서 받아 새로 저장할 학교 (ID·일시는 DB가 채움)
    public static School fromNeis(String schoolCode, String officeCode, String schoolName,
                                  String schoolType, String address, String regionCode) {
        return new School(null, schoolCode, officeCode, schoolName, schoolType, address, regionCode, null, null);
    }
}