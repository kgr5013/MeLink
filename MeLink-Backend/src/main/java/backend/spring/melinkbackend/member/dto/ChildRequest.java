package backend.spring.melinkbackend.member.dto;

import jakarta.validation.constraints.*;

public record ChildRequest(
        @NotBlank @Size(max = 50) String childName,
        @NotNull @Positive Long schoolId,
        @NotNull @Min(1) @Max(6) Integer grade
) {}
