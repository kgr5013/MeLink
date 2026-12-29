package backend.spring.melinkbackend.ai.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.spring.melinkbackend.ai.client.GeminiClient;
import backend.spring.melinkbackend.ai.dto.LetterExtraction;
import backend.spring.melinkbackend.ai.dto.LetterSummary;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class NoticeAiSchedulerTest {
    @Autowired
    private NoticeAiScheduler noticeAiScheduler;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private GeminiClient geminiClient;

    @Test
    @DisplayName("TEST-LETTER-038 대기 중인 통신문을 처리하면 완료 상태가 된다")
    void TEXT_READY_통신문을_처리하면_COMPLETED가_된다() {
        Long noticeId = insertNotice("TEXT_READY");

        // 1. 상황: Gemini가 이렇게 답한다고 정해 둔다
        given(geminiClient.ask(anyString(), anyString(), eq(LetterExtraction.class)))
                .willReturn(new LetterExtraction("신청", "2026-10-01", false,
                        List.of("캠프 신청"), List.of("Đăng ký trại"), List.of(), List.of(), "홈페이지 신청", null));
        given(geminiClient.ask(anyString(), anyString(), eq(LetterSummary.class)))
                .willReturn(new LetterSummary("title", "vi", "vi 정리", "ko", "ko 정리"));

        // 2. 실행: 1분 기다리는 대신 직접 부른다
        noticeAiScheduler.processPendingNotices();

        // 3. 확인: DB 상태가 바뀌었나
        assertThat(findStatus(noticeId)).isEqualTo("COMPLETED");
    }

    @Test
    @DisplayName("TEST-LETTER-039 AI가 실패하면 실패 상태가 된다")
    void AI가_실패하면_FAILED가_된다() {
        Long noticeId = insertNotice("TEXT_READY");

        // 1. 상황: 첫 번째 호출(추출)에서 바로 실패한다
        given(geminiClient.ask(anyString(), anyString(), eq(LetterExtraction.class)))
                .willThrow(new RuntimeException("429 Too Many Requests"));

        // 2. 실행: 예외가 밖으로 나오면 이 테스트는 실패한다
        noticeAiScheduler.processPendingNotices();

        // 3. 확인
        assertThat(findStatus(noticeId)).isEqualTo("FAILED");
    }

    @Test
    @DisplayName("TEST-LETTER-040 대기 상태가 아닌 통신문은 건너뛴다")
    void TEXT_READY가_아닌_통신문은_건너뛴다() {
        Long noticeId = insertNotice("COMPLETED");

        noticeAiScheduler.processPendingNotices();

        // 상태가 그대로이고, Gemini를 한 번도 부르지 않았다
        assertThat(findStatus(noticeId)).isEqualTo("COMPLETED");
        verify(geminiClient, never()).ask(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("TEST-LETTER-047 계속 실패하면 자동 재시도는 2번에서 멈춘다")
    void 자동_재시도는_2번까지만_한다() {
        Long noticeId = insertNotice("TEXT_READY");
        given(geminiClient.ask(anyString(), anyString(), eq(LetterExtraction.class)))
                .willThrow(new RuntimeException("429 Too Many Requests"));

        for (int i = 0; i < 5; i++) {
            noticeAiScheduler.processPendingNotices();
        }

        assertThat(findStatus(noticeId)).isEqualTo("FAILED");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT retry_count FROM notice_ai_results WHERE notice_id = ?", Integer.class, noticeId)).isEqualTo(2);
    }

    @Test
    @DisplayName("TEST-LETTER-048 처리 중에 멈춘 통신문은 서버가 켜질 때 대기 상태로 돌아간다")
    void 멈춘_통신문을_대기_상태로_돌린다() {
        Long stuck = insertNotice("PROCESSING");
        Long completed = insertNotice("COMPLETED");

        noticeAiScheduler.resetStuckNotices();

        assertThat(findStatus(stuck)).isEqualTo("TEXT_READY");
        assertThat(findStatus(completed)).isEqualTo("COMPLETED");
    }

    private Long insertNotice(String status) {
        jdbcTemplate.update("INSERT INTO schools (school_code, office_code, school_name) "
                + "VALUES ('TEST-AI', 'J10', '테스트초등학교') "
                + "ON DUPLICATE KEY UPDATE school_id = LAST_INSERT_ID(school_id)");
        Long schoolId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        jdbcTemplate.update("INSERT INTO notices (school_id, notice_type, title, original_text, visibility, processing_status) "
                + "VALUES (?, 'LETTER', '캠프 신청 안내', '본문', 'SCHOOL', ?)", schoolId, status);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private String findStatus(Long noticeId) {
        return jdbcTemplate.queryForObject(
                "SELECT processing_status FROM notices WHERE notice_id = ?", String.class, noticeId);
    }
}