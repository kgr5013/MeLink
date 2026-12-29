package backend.spring.melinkbackend.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public final class ModerationDto {
    private ModerationDto() {}

    public record Content(long id, String school, String author, String title, String body,
                          boolean hidden, LocalDateTime createdAt) {}
    public record Report(long reportId, String targetType, long targetId, String reason, String description,
                         String status, Long processedBy, LocalDateTime processedAt, LocalDateTime createdAt) {}
    public record Detail(Report report, Content original, boolean canHide, boolean review) {}
    public record Decision(@NotNull Boolean hide) {}
    // 급식 메뉴는 titleVi(메뉴 이름)와 contentVi(재료 설명)만 쓴다.
    public record Review(long id, String title, String source, String korean, String vietnamese,
                         LocalDateTime reviewedAt, String titleVi, String summaryKo, String summaryVi,
                         String contentKo, String contentVi) {}
    public record ReviewEdit(@Size(max = 255, message = "제목은 255자까지 쓸 수 있습니다.") String titleVi,
                             @Size(max = 1000, message = "요약은 1000자까지 쓸 수 있습니다.") String summaryKo,
                             @Size(max = 1000, message = "요약은 1000자까지 쓸 수 있습니다.") String summaryVi,
                             @Size(max = 10000, message = "내용은 10000자까지 쓸 수 있습니다.") String contentKo,
                             @Size(max = 10000, message = "내용은 10000자까지 쓸 수 있습니다.") String contentVi) {}
    public record School(long schoolId, String schoolName) {}
    public record Page<T>(List<T> items, boolean hasNext) {}
}
