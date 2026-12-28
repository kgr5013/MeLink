package backend.spring.melinkbackend.ai.dto;

import java.time.LocalDateTime;

public record LetterListResponse(Long noticeId, Long schoolId, String schoolName, String noticeType,
                                 String title, String titleVi, String category, LocalDateTime dueDate, Boolean replyRequired,
                                 String summaryKo, String summaryVi, String processingStatus,
                                 LocalDateTime publishedAt) {
}
