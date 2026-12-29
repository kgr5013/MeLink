package backend.spring.melinkbackend.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public record AdminMemberDto(long memberId, String nickname, String email, String status,
                             LocalDateTime createdAt, String subscriptionStatus) {
    public record Page(List<AdminMemberDto> members, long total, int page, int size) {}

    public record Detail(AdminMemberDto member, List<String> followedSchools, List<String> childSchools,
                         String suspensionReason) {}

    public record StatusRequest(@NotNull Boolean suspended, @Size(max = 255) String reason) {}
}
