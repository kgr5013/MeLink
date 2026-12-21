package backend.spring.melinkbackend.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record IdRecoveryDto(@NotBlank @Size(max = 50) String nickname,
                            @NotBlank @Pattern(regexp = "[0-9]{6}") String code) {}
