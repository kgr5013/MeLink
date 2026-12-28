package backend.spring.melinkbackend.report.domain;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

// reports 테이블과 1:1
@Getter
@NoArgsConstructor
public class Report {

    private Long reportId;
    private Long reporterId;
    private String targetType;
    private Long targetId;
    private String reportReason;
    private String reportContent;
    private String status;
    private Long processedBy;
    private LocalDateTime processedAt;
    private LocalDateTime createdAt;

    public Report(Long reporterId, String targetType, Long targetId, String reportReason, String reportContent, String status) {
        this.reporterId = reporterId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.reportReason = reportReason;
        this.reportContent = reportContent;
        this.status = status;
    }
}