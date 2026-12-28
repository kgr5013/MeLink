package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import backend.spring.melinkbackend.ai.dto.LetterCompareResponse;
import backend.spring.melinkbackend.ai.dto.LetterDetailRow;
import backend.spring.melinkbackend.ai.mapper.LetterMapper;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.school.mapper.SchoolMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

// 원문·정리문 비교 조회 (DB 없이 확인)
class LetterCompareTest {

    private static final Long MEMBER_ID = 1L;
    private static final Long NOTICE_ID = 10L;

    private final LetterMapper letterMapper = mock(LetterMapper.class);
    private final SchoolMapper schoolMapper = mock(SchoolMapper.class);
    private final LetterService letterService =
            new LetterServiceImpl(letterMapper, schoolMapper, JsonMapper.builder().build());

    @Test
    @DisplayName("유료 회원은 원문과 정리문을 함께 볼 수 있다")
    void premiumMember() {
        givenLetter("COMPLETED", true);

        LetterCompareResponse compare = letterService.compareLetter(MEMBER_ID, NOTICE_ID);

        assertThat(compare).isEqualTo(new LetterCompareResponse(NOTICE_ID, "원문", "정리문", "nội dung"));
    }

    @Test
    @DisplayName("무료 회원은 비교할 수 없다")
    void freeMember() {
        givenLetter("COMPLETED", false);

        assertFails(ErrorCode.PAID_ONLY);
    }

    @Test
    @DisplayName("볼 수 없는 통신문은 유료 회원도 비교할 수 없다")
    void notVisibleLetter() {
        when(schoolMapper.isPremiumMember(MEMBER_ID)).thenReturn(true);

        assertFails(ErrorCode.NOT_FOUND);
    }

    @Test
    @DisplayName("정리가 끝나지 않은 통신문은 비교할 수 없다")
    void notCompletedLetter() {
        givenLetter("TEXT_READY", true);

        assertFails(ErrorCode.INVALID_REQUEST);
    }

    private void givenLetter(String status, boolean premium) {
        when(schoolMapper.isPremiumMember(MEMBER_ID)).thenReturn(premium);
        when(letterMapper.findLetter(MEMBER_ID, NOTICE_ID)).thenReturn(new LetterDetailRow(
                NOTICE_ID, 100L, "테스트초등학교", "LETTER", "제목", "tiêu đề", "NOTICE", null, false,
                "요약", "tóm tắt", "정리문", "nội dung", null, "원문", status, null));
    }

    private void assertFails(ErrorCode expected) {
        assertThatThrownBy(() -> letterService.compareLetter(MEMBER_ID, NOTICE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }
}
