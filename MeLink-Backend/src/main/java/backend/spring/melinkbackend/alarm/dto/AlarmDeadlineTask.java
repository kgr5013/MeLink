package backend.spring.melinkbackend.alarm.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// 마감 알림 대상 할 일
@Getter
@Setter
@NoArgsConstructor
public class AlarmDeadlineTask {

    private Long taskId;
    private Long memberId;
    private String language;
    private Long noticeId;
    private String taskTitle;
    private String taskTitleVi;
    private LocalDateTime dueDate;
}