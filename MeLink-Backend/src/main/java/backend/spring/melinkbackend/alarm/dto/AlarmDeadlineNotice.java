package backend.spring.melinkbackend.alarm.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 무료 회원 마감 알림 대상 가정통신문
@Getter
@Setter
@NoArgsConstructor
public class AlarmDeadlineNotice {

    private Long noticeId;
    private Long memberId;
    private String language;
    private String title;
    private String titleVi;
}
