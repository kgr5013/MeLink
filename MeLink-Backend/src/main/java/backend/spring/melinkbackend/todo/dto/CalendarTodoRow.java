package backend.spring.melinkbackend.todo.dto;

import java.time.LocalDate;

// 마감일이 있는 할 일과, 그 할 일로 만든 캘린더 일정(아직 없으면 event 쪽은 null)
public record CalendarTodoRow(
        Long taskId,
        String taskTitle,
        String taskDescription,
        LocalDate dueDate,
        boolean completed,
        Long eventId,
        String eventTitle,
        String eventDescription,
        LocalDate eventDate,
        String googleEventId,
        String syncStatus
) {
}
