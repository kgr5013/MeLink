package backend.spring.melinkbackend.ai.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

// notice_ai_results 테이블과 1:1
@Getter
@NoArgsConstructor
public class AiResult {

    private Long aiResultId;
    private Long noticeId;
    private String titleVi;
    private String summaryKo;
    private String summaryVi;
    private String contentKo;
    private String contentVi;
    private String translatedContent;
    private String analysisData;
    private String processingStatus;
    private Integer retryCount;
    private String errorMessage;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
}