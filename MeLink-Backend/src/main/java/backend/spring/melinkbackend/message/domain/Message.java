package backend.spring.melinkbackend.message.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

// messages 테이블과 1:1
@Getter
@NoArgsConstructor
public class Message {

    private Long messageId;
    private Long schoolId;
    private Long senderId;
    private Long receiverId;
    private String content;
    private Boolean isRead;
    private LocalDateTime readAt;
    private Boolean senderDeleted;
    private Boolean receiverDeleted;
    private LocalDateTime createdAt;

    public Message(Long schoolId, Long senderId, Long receiverId, String content) {
        this.schoolId = schoolId;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.content = content;
    }
}