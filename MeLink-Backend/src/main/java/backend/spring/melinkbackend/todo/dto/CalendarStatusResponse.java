package backend.spring.melinkbackend.todo.dto;

// 연동 상태. status: OFF(연결 안 됨), CONNECTED(연결됨), RECONNECT(다시 연결 필요)
public record CalendarStatusResponse(String status, String email, int syncedCount, int failedCount) {
}
