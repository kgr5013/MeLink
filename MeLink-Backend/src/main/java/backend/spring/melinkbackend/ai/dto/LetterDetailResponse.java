package backend.spring.melinkbackend.ai.dto;

import java.time.LocalDateTime;
import java.util.List;

// 가정통신문 상세 응답
public record LetterDetailResponse(
        Long noticeId,
        Long schoolId,
        String schoolName,
        String noticeType,
        String title,
        String titleVi,
        String category,
        LocalDateTime dueDate,
        String summaryKo,
        String summaryVi,
        String processingStatus,
        LocalDateTime publishedAt,
        boolean premium,
        // 아래는 유료 회원에게만 보낸다. 무료 회원은 null
        Boolean replyRequired,
        String contentKo,
        String contentVi,
        List<String> tasks,
        List<String> tasksVi,
        List<String> supplies,
        List<String> suppliesVi,
        String applicationMethod,
        String applicationMethodVi,
        // AI 처리에 실패했을 때만 요금제와 관계없이 보낸다
        String originalText
) {
}
