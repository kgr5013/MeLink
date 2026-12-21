package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import backend.spring.melinkbackend.ai.client.GeminiClient;
import backend.spring.melinkbackend.ai.domain.AiResult;
import backend.spring.melinkbackend.ai.dto.LetterExtraction;
import backend.spring.melinkbackend.ai.mapper.AiMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

// Gemini는 가짜로 바꾸고 저장 로직만 확인한다. 테스트가 끝나면 데이터는 되돌려진다.
@SpringBootTest
@Transactional
class AiLetterServiceDbTest {

    private static final LocalDate PUBLISHED_DATE = LocalDate.of(2026, 9, 28);

    @Autowired
    private AiLetterService aiLetterService;

    @Autowired
    private AiMapper aiMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private GeminiClient geminiClient;

    private Long noticeId;

    @BeforeEach
    void setUp() {
        // 테스트용 학교가 이미 있으면 그 학교를 쓴다.
        jdbcTemplate.update("INSERT INTO schools (school_code, office_code, school_name) "
                + "VALUES ('TEST-AI', 'J10', '테스트초등학교') "
                + "ON DUPLICATE KEY UPDATE school_id = LAST_INSERT_ID(school_id)");
        Long schoolId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        jdbcTemplate.update("INSERT INTO notices (school_id, notice_type, title, source_type, visibility, processing_status) "
                + "VALUES (?, 'LETTER', '캠프 신청 안내', 'API', 'SCHOOL', 'PROCESSING')", schoolId);
        noticeId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void 추출_결과를_저장한다() {
        given(geminiClient.ask(anyString(), anyString(), eq(LetterExtraction.class)))
                .willReturn(new LetterExtraction("신청", "2026-10-01", false,
                        List.of("홈페이지에서 학생 회원가입", "캠프 신청"), List.of(), "홈페이지 선착순 신청"));

        aiLetterService.analyzeAndSave(noticeId, "본문", PUBLISHED_DATE);

        AiResult result = aiMapper.findAiResultByNoticeId(noticeId);
        assertThat(result.getProcessingStatus()).isEqualTo("ANALYZED");
        assertThat(result.getAnalysisData()).contains("캠프 신청");

        Map<String, Object> notice = jdbcTemplate.queryForMap(
                "SELECT category, DATE(due_date) AS due_date FROM notices WHERE notice_id = ?", noticeId);
        assertThat(notice.get("category")).isEqualTo("APPLICATION");
        assertThat(notice.get("due_date").toString()).isEqualTo("2026-10-01");
    }

    @Test
    void 실패하면_실패_상태와_사유를_저장한다() {
        given(geminiClient.ask(anyString(), anyString(), eq(LetterExtraction.class)))
                .willThrow(new RuntimeException("429 Too Many Requests"));

        assertThatThrownBy(() -> aiLetterService.analyzeAndSave(noticeId, "본문", PUBLISHED_DATE))
                .isInstanceOf(RuntimeException.class);

        AiResult result = aiMapper.findAiResultByNoticeId(noticeId);
        assertThat(result.getProcessingStatus()).isEqualTo("FAILED");
        assertThat(result.getErrorMessage()).contains("429");
    }
}