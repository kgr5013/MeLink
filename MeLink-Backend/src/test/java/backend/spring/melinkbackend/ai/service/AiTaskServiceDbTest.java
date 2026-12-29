package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.LetterCategory;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// 회원별 할 일 생성 확인. 테스트가 끝나면 데이터는 되돌려진다.
@SpringBootTest
@Transactional
class AiTaskServiceDbTest {

    @Autowired
    private AiTaskService aiTaskService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long paidMember1;
    private Long paidMember2;
    private Long freeMember;

    // 유료 2명, 무료 1명이 같은 학교를 팔로우한 상황
    @BeforeEach
    void setUp() {
        schoolId = insert("INSERT INTO schools (school_code, office_code, school_name) "
                + "VALUES ('TEST-TASK', 'J10', '테스트초등학교')");
        Long planId = insert("INSERT INTO subscription_plans (plan_name, price, duration_days, is_active) "
                + "VALUES ('TEST-PLAN', 4900, 30, TRUE)");

        paidMember1 = insertMember("task-paid1");
        paidMember2 = insertMember("task-paid2");
        freeMember = insertMember("task-free");

        for (Long memberId : List.of(paidMember1, paidMember2)) {
            insert("INSERT INTO subscriptions (member_id, plan_id, start_date, end_date, status) "
                    + "VALUES (?, ?, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), 'ACTIVE')", memberId, planId);
        }
        for (Long memberId : List.of(paidMember1, paidMember2, freeMember)) {
            insert("INSERT INTO school_follows (member_id, school_id) VALUES (?, ?)", memberId, schoolId);
        }
    }

    @Test
    @DisplayName("TEST-LETTER-019 팔로우한 유료 회원에게만 할 일을 만든다")
    void 팔로우한_유료_회원에게만_할_일을_만든다() {
        Long noticeId = insertNotice("LETTER", null);

        int count = aiTaskService.createTasks(noticeId, analysis(LocalDate.of(2026, 10, 1)));

        assertThat(count).isEqualTo(4); // 유료 2명 x 할 일 2개
        assertThat(countTasks(noticeId, paidMember1)).isEqualTo(2);
        assertThat(countTasks(noticeId, paidMember2)).isEqualTo(2);
        assertThat(countTasks(noticeId, freeMember)).isZero();

        Map<String, Object> task = jdbcTemplate.queryForMap(
                "SELECT category, task_title_vi, DATE_FORMAT(due_date, '%Y-%m-%d %H:%i') AS due_date FROM tasks "
                        + "WHERE notice_id = ? AND member_id = ? AND task_title = '캠프 신청'", noticeId, paidMember1);
        assertThat(task.get("category")).isEqualTo("APPLICATION");
        assertThat(task.get("due_date")).isEqualTo("2026-10-01 23:59");
        assertThat(task.get("task_title_vi")).isEqualTo("Đăng ký trại");
    }

    @Test
    @DisplayName("TEST-LETTER-019 두 번 실행해도 할 일이 중복되지 않는다")
    void 두_번_실행해도_중복되지_않는다() {
        Long noticeId = insertNotice("LETTER", null);
        aiTaskService.createTasks(noticeId, analysis(null));

        int secondCount = aiTaskService.createTasks(noticeId, analysis(null));

        assertThat(secondCount).isZero();
        assertThat(countTasks(noticeId, paidMember1)).isEqualTo(2);
    }

    @Test
    @DisplayName("TEST-LETTER-020 알림장 할 일은 올린 본인에게만 만든다")
    void 알림장은_올린_본인에게만_만든다() {
        Long noticeId = insertNotice("MEMO", paidMember1); // 알림장 유형 값은 정해지면 바꾼다

        aiTaskService.createTasks(noticeId, analysis(null));

        assertThat(countTasks(noticeId, paidMember1)).isEqualTo(2);
        assertThat(countTasks(noticeId, paidMember2)).isZero();
    }

    @Test
    @DisplayName("TEST-LETTER-037 추출된 할 일이 없으면 아무것도 만들지 않는다")
    void 할_일이_없으면_아무것도_만들지_않는다() {
        Long noticeId = insertNotice("LETTER", null);

        int count = aiTaskService.createTasks(noticeId,
                new LetterAnalysis(LetterCategory.NOTICE, null, false, List.of(), List.of(), List.of(), List.of(), null, null));

        assertThat(count).isZero();
        assertThat(countTasks(noticeId, paidMember1)).isZero();
    }

    private LetterAnalysis analysis(LocalDate dueDate) {
        return new LetterAnalysis(LetterCategory.APPLICATION, dueDate, false,
                List.of("학생 회원가입", "캠프 신청"), List.of("Đăng ký tài khoản", "Đăng ký trại"),
                List.of(), List.of(), "홈페이지 신청", "Đăng ký trên trang web");
    }

    private Long insertMember(String name) {
        return insert("INSERT INTO members (email, password_hash, nickname, language, role, status) "
                + "VALUES (?, 'hash', ?, 'vi', 'USER', 'ACTIVE')", name + "@test.com", name);
    }

    private Long insertNotice(String noticeType, Long uploaderId) {
        return insert("INSERT INTO notices (school_id, uploader_id, notice_type, title, visibility, processing_status) "
                + "VALUES (?, ?, ?, '캠프 신청 안내', 'SCHOOL', 'PROCESSING')", schoolId, uploaderId, noticeType);
    }

    private Long insert(String sql, Object... args) {
        jdbcTemplate.update(sql, args);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private int countTasks(Long noticeId, Long memberId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tasks WHERE notice_id = ? AND member_id = ?", Integer.class, noticeId, memberId);
    }
}
