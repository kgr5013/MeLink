package backend.spring.melinkbackend.school.dto;

import jakarta.validation.constraints.NotNull;

public record SchoolFollowRequest(@NotNull Long schoolId) {
}