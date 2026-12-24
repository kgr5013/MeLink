package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import backend.spring.melinkbackend.ai.client.GeminiClient;
import backend.spring.melinkbackend.ai.domain.AiResult;
import backend.spring.melinkbackend.ai.dto.LetterExtraction;
import backend.spring.melinkbackend.ai.dto.LetterSummary;
import backend.spring.melinkbackend.ai.mapper.AiMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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

        jdbcTemplate.update("INSERT INTO notices (school_id, notice_type, title, visibility, processing_status) "
                + "VALUES (?, 'LETTER', '캠프 신청 안내', 'SCHOOL', 'PROCESSING')", schoolId);
        noticeId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    @DisplayName("TEST-LETTER-015 추출 결과를 정해진 형식으로 저장한다")
    void 추출_결과를_저장한다() {
        given(geminiClient.ask(anyString(), anyString(), eq(LetterExtraction.class)))
                .willReturn(new LetterExtraction("신청", "2026-10-01", false,
                        List.of("홈페이지에서 학생 회원가입", "캠프 신청"),
                        List.of("Đăng ký tài khoản học sinh", "Đăng ký trại"),
                        List.of(), List.of(), "홈페이지 선착순 신청", "Đăng ký trên trang web"));

        aiLetterService.analyzeAndSave(noticeId, "본문", PUBLISHED_DATE);

        AiResult result = aiMapper.findAiResultByNoticeId(noticeId);
        assertThat(result.getProcessingStatus()).isEqualTo("ANALYZED");
        assertThat(result.getAnalysisData()).contains("캠프 신청", "Đăng ký trại");

        Map<String, Object> notice = jdbcTemplate.queryForMap(
                "SELECT category, DATE(due_date) AS due_date FROM notices WHERE notice_id = ?", noticeId);
        assertThat(notice.get("category")).isEqualTo("APPLICATION");
        assertThat(notice.get("due_date").toString()).isEqualTo("2026-10-01");
    }

    @Test
    @DisplayName("TEST-LETTER-023 AI 호출이 실패하면 실패 상태와 사유를 저장한다")
    void 실패하면_실패_상태와_사유를_저장한다() {
        given(geminiClient.ask(anyString(), anyString(), eq(LetterExtraction.class)))
                .willThrow(new RuntimeException("429 Too Many Requests"));

        assertThatThrownBy(() -> aiLetterService.analyzeAndSave(noticeId, "본문", PUBLISHED_DATE))
                .isInstanceOf(RuntimeException.class);

        AiResult result = aiMapper.findAiResultByNoticeId(noticeId);
        assertThat(result.getProcessingStatus()).isEqualTo("FAILED");
        assertThat(result.getErrorMessage()).contains("429");
    }

    @Test
    @DisplayName("TEST-LETTER-022 요약과 정리문을 한국어·베트남어로 저장한다")
    void 요약_결과를_저장한다() {
        // 순서 주의: titleVi, summaryVi, contentVi, summaryKo, contentKo
        given(geminiClient.ask(anyString(), anyString(), eq(LetterSummary.class)))
                .willReturn(new LetterSummary(
                        "Đăng ký trại AI·SW", "Thông báo đăng ký trại AI·SW.", "- Nội dung: Trại AI·SW",
                        "AI·SW 캠프 신청 안내입니다.", "- 무엇: AI·SW 캠프"));

        aiLetterService.summarizeAndSave(noticeId, "제목", "본문");

        AiResult result = aiMapper.findAiResultByNoticeId(noticeId);
        assertThat(result.getProcessingStatus()).isEqualTo("COMPLETED");
        assertThat(result.getTitleVi()).isEqualTo("Đăng ký trại AI·SW");
        assertThat(result.getSummaryKo()).isEqualTo("AI·SW 캠프 신청 안내입니다.");
        assertThat(result.getSummaryVi()).startsWith("Thông báo");
        assertThat(result.getContentKo()).contains("무엇");
        assertThat(result.getContentVi()).contains("Nội dung");
    }

    @Test
    @DisplayName("TEST-LETTER-036 추출 다음 요약하면 두 결과가 모두 남는다")
    void 추출_다음_요약하면_두_결과가_모두_남는다() {
        given(geminiClient.ask(anyString(), anyString(), eq(LetterExtraction.class)))
                .willReturn(new LetterExtraction("신청", "2026-10-01", false,
                        List.of("캠프 신청"), List.of("Đăng ký trại"), List.of(), List.of(), "홈페이지 신청", null));
        given(geminiClient.ask(anyString(), anyString(), eq(LetterSummary.class)))
                .willReturn(new LetterSummary("title", "vi", "vi 정리", "ko", "ko 정리"));

        aiLetterService.analyzeAndSave(noticeId, "본문", PUBLISHED_DATE);
        aiLetterService.summarizeAndSave(noticeId, "제목", "본문");

        AiResult result = aiMapper.findAiResultByNoticeId(noticeId);
        assertThat(result.getAnalysisData()).contains("캠프 신청");   // 추출 결과가 안 지워졌는지
        assertThat(result.getSummaryKo()).isEqualTo("ko");
        assertThat(result.getProcessingStatus()).isEqualTo("COMPLETED");
    }

    @Test
    @DisplayName("TEST-LETTER-035 정리문이 비어 있으면 실패로 저장한다")
    void 요약이_비어_있으면_실패로_저장한다() {
        given(geminiClient.ask(anyString(), anyString(), eq(LetterSummary.class)))
                .willReturn(new LetterSummary("title", "vi", "", "ko", "ko 정리"));

        assertThatThrownBy(() -> aiLetterService.summarizeAndSave(noticeId, "제목", "본문"))
                .isInstanceOf(RuntimeException.class);

        AiResult result = aiMapper.findAiResultByNoticeId(noticeId);
        assertThat(result.getProcessingStatus()).isEqualTo("FAILED");
        assertThat(result.getErrorMessage()).contains("비어");
    }
}