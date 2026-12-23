package backend.spring.melinkbackend.feed.dto;

import java.time.LocalDate;

// 마감 임박 할 일 한 줄
public record FeedTaskResponse(
        Long taskId,
        String taskTitle,
        String category,
        LocalDate dueDate
) {
}