package backend.spring.melinkbackend.member.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

public final class ProfileDto {
    private ProfileDto() {}

    public record Account(String nickname, String email, String role, String language, boolean notifications) {}
    public record School(long schoolId, String schoolName, boolean representative) {}
    public record Plan(boolean premium, LocalDateTime endsAt, LocalDateTime nextBillingAt) {}
    public record Profile(Account account, List<School> schools, Plan plan) {}
    public record Changes(@NotBlank @Size(max = 50) String nickname, @NotNull Boolean notifications) {}
    public record Withdrawal(@NotBlank @Size(max = 72) String password, @AssertTrue boolean confirmed) {
        @Override public String toString() { return "Withdrawal[redacted]"; }
    }
}
