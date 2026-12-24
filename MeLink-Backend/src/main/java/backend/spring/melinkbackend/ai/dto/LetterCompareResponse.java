package backend.spring.melinkbackend.ai.dto;

// 원문·정리문 비교 응답 (유료 전용)
public record LetterCompareResponse(
        Long noticeId,
        String originalText,
        String contentKo,
        String contentVi
) {
}
