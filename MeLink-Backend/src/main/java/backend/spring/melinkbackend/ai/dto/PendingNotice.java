package backend.spring.melinkbackend.ai.dto;

import java.time.LocalDateTime;

public record PendingNotice(Long noticeId, String title, String originalText, LocalDateTime publishedAt) {
}
