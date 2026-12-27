package backend.spring.melinkbackend.todo.dto;

import jakarta.validation.constraints.NotNull;

public record TodoCompleteRequest(@NotNull Boolean completed) {
}
