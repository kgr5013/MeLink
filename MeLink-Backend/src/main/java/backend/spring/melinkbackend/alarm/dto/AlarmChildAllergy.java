package backend.spring.melinkbackend.alarm.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 알레르기를 등록한 자녀와 보호자
@Getter
@Setter
@NoArgsConstructor
public class AlarmChildAllergy {

    private Long memberId;
    private Long schoolId;
    private String language;
    private String allergyCodesEnc;
}