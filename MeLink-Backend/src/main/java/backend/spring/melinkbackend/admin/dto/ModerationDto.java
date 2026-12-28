package backend.spring.melinkbackend.admin.dto;

import jakarta.validation.constraints.NotNull;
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
    public record Review(long id, String title, String source, String korean, String vietnamese,
                         LocalDateTime reviewedAt) {}
    public record School(long schoolId, String schoolName) {}
    public record Page<T>(List<T> items, boolean hasNext) {}
}
