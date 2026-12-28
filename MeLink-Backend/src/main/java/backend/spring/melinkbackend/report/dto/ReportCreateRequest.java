package backend.spring.melinkbackend.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// targetType: POST, COMMENT, MESSAGE, NOTICE(정리문 오류), MEAL_ITEM(메뉴 설명 오류)
// targetId: 그 대상의 ID. MEAL_ITEM은 meal_items.meal_item_id
public record ReportCreateRequest(
        @NotBlank String targetType,
        @NotNull Long targetId,
        @NotBlank String reason,
        @Size(max = 500) String content
) {
}