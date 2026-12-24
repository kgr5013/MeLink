package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.LetterCategory;
import backend.spring.melinkbackend.ai.dto.LetterExtraction;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// AI 응답 검증만 확인한다. DB와 Gemini가 필요 없다.
class AiLetterServiceTest {

    private final AiLetterServiceImpl service = new AiLetterServiceImpl(null, null, null, null);

    @Test
    @DisplayName("TEST-LETTER-016 마감일이 없으면 비워 둔다")
    void noDueDate() {
        assertThat(convert("신청", null).dueDate()).isNull();
    }

    @Test
    @DisplayName("TEST-LETTER-017 존재하지 않는 날짜는 저장하지 않는다")
    void invalidDueDate() {
        assertThat(convert("신청", "2026-02-30").dueDate()).isNull();
    }

    @Test
    @DisplayName("TEST-LETTER-018 목록에 없는 카테고리는 안내로 바꾼다")
    void unknownCategory() {
        assertThat(convert("기타", null).category()).isEqualTo(LetterCategory.NOTICE);
    }

    private LetterAnalysis convert(String category, String dueDate) {
        return service.toAnalysis(
                new LetterExtraction(category, dueDate, false, List.of(), List.of(), null));
    }
}
