package backend.spring.melinkbackend.todo.dto;

import java.time.LocalDate;

// 할 일 한 개. noticeId와 noticeTitle은 출처 가정통신문 (없으면 null)
public record TodoResponse(
        Long taskId,
        String taskTitle,
        String taskDescription,
        LocalDate dueDate,
        boolean replyRequired,
        boolean completed,
        Long noticeId,
        String noticeTitle
) {
}
