package backend.spring.melinkbackend.alarm.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 알림 받을 회원과 사용 언어
@Getter
@Setter
@NoArgsConstructor
public class AlarmRecipient {

    private Long memberId;
    private String language;
}