package backend.spring.melinkbackend.member.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public final class AllergyDto {
    private AllergyDto() {}

    public record Item(int number, String nameKo, String nameVi) {}
    public record Settings(boolean agreed, List<Integer> numbers, boolean configured) {}
    public record Selection(@AssertTrue boolean agreed,
                            @NotEmpty @Size(max = 19) List<@NotNull @Min(1) @Max(19) Integer> numbers) {
        @Override public String toString() { return "Selection[redacted]"; }
    }
}
