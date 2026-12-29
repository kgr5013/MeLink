package backend.spring.melinkbackend.message.dto;

// 안 읽은 쪽지 개수 (헤더와 쪽지함에 표시)
public record MessageUnreadResponse(int unreadCount) {
}