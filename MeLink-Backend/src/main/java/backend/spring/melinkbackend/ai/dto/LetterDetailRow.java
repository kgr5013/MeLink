package backend.spring.melinkbackend.ai.dto;

import java.time.LocalDateTime;

// 상세 조회 쿼리 한 행. 필드 순서는 SELECT 컬럼 순서와 같아야 한다.
public record LetterDetailRow(
        Long noticeId,
        Long schoolId,
        String schoolName,
        String noticeType,
        String title,
        String titleVi,
        String category,
        LocalDateTime dueDate,
        boolean replyRequired,
        String summaryKo,
        String summaryVi,
        String contentKo,
        String contentVi,
        String analysisData,
        String originalText,
        String processingStatus,
        LocalDateTime publishedAt
) {
}
