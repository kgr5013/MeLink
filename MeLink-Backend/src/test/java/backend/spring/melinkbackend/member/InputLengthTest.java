package backend.spring.melinkbackend.member;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.admin.dto.AdminMemberDto;
import backend.spring.melinkbackend.member.dto.AuthRequest;
import backend.spring.melinkbackend.member.dto.ProfileDto;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// 입력 길이 제한이 DB 컬럼 길이와 같은지 확인 (nickname 30자, 정지 사유 255자)
class InputLengthTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    @DisplayName("닉네임은 30자까지, 31자는 막는다")
    void nickname() {
        assertThat(validator.validate(new AuthRequest.Check("가".repeat(30)))).isEmpty();
        assertThat(validator.validate(new AuthRequest.Check("가".repeat(31)))).isNotEmpty();
        assertThat(validator.validate(new ProfileDto.Changes("가".repeat(31), false))).isNotEmpty();
    }

    @Test
    @DisplayName("정지 사유는 255자까지, 256자는 막는다")
    void reason() {
        assertThat(validator.validate(new AdminMemberDto.StatusRequest(true, "가".repeat(255)))).isEmpty();
        assertThat(validator.validate(new AdminMemberDto.StatusRequest(true, "가".repeat(256)))).isNotEmpty();
    }
}
