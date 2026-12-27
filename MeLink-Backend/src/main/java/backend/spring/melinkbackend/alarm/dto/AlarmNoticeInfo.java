package backend.spring.melinkbackend.alarm.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 가정통신문 알림에 필요한 공지 정보
@Getter
@Setter
@NoArgsConstructor
public class AlarmNoticeInfo {

    private Long schoolId;
    private Long uploaderId;
    private String title;
    private String titleVi;
}