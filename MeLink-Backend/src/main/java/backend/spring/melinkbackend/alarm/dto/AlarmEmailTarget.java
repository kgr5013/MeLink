package backend.spring.melinkbackend.alarm.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 알림 메일 받을 회원 정보
@Getter
@Setter
@NoArgsConstructor
public class AlarmEmailTarget {
    private Long memberId;
    private String email;
    private Boolean emailEnabled;
}