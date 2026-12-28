package backend.spring.melinkbackend.todo.dto;

// 할 일이 지워져서 구글에서도 지워야 하는 일정
public record CalendarDeletedRow(Long eventId, String googleEventId) {
}
