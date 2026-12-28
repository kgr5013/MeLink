package backend.spring.melinkbackend.todo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record TodoUpdateRequest(
        @NotBlank @Size(max = 255) String taskTitle,
        @NotNull LocalDate dueDate
) {
}
