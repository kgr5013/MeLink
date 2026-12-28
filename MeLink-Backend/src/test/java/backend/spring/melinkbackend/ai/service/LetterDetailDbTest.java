package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.ai.dto.LetterDetailResponse;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.support.DbTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class LetterDetailDbTest extends DbTestSupport {

    @Autowired
    private LetterService letterService;

    private Long freeId;
    private Long premiumId;
    private Long outsiderId;
    private Long schoolId;

    // 무료·유료 회원은 학교를 팔로우하고, outsider는 팔로우하지 않은 상황
    @BeforeEach
    void setUp() {
        schoolId = insertSchool("TEST-A", "테스트가람초등학교");
        freeId = insertMember("detail-free");
        premiumId = insertMember("detail-premium");
        outsiderId = insertMember("detail-outsider");
        insertFollow(freeId, schoolId, true);
        insertFollow(premiumId, schoolId, true);
        makePremium(premiumId);
    }

    @Test
    @DisplayName("TEST-LETTER-027 무료 회원에게는 정리문과 할 일을 보내지 않는다")
    void freeMember() {
        LetterDetailResponse letter = letterService.findLetter(freeId, insertCompletedLetter());

        assertThat(letter.title()).isEqualTo("캠프 신청 안내");
        assertThat(letter.category()).isEqualTo("APPLICATION");
        assertThat(letter.dueDate()).isNotNull();
        assertThat(letter.titleVi()).isEqualTo("Đăng ký trại");
        assertThat(letter.summaryVi()).isEqualTo("tóm tắt");
        assertThat(letter.premium()).isFalse();
        assertThat(letter.replyRequired()).isNull();
        assertThat(letter.contentKo()).isNull();
        assertThat(letter.contentVi()).isNull();
        assertThat(letter.tasks()).isNull();
        assertThat(letter.originalText()).isNull();
    }

    @Test
    @DisplayName("TEST-LETTER-028 유료 회원에게는 정리문과 할 일까지 보낸다")
    void premiumMember() {
        LetterDetailResponse letter = letterService.findLetter(premiumId, insertCompletedLetter());

        assertThat(letter.premium()).isTrue();
        assertThat(letter.replyRequired()).isTrue();
        assertThat(letter.contentKo()).isEqualTo("정리문");
        assertThat(letter.contentVi()).isEqualTo("nội dung");
        assertThat(letter.tasks()).containsExactly("회원가입", "캠프 신청");
        assertThat(letter.tasksVi()).containsExactly("Đăng ký tài khoản", "Đăng ký trại");
        assertThat(letter.supplies()).containsExactly("필기구");
        assertThat(letter.applicationMethod()).isEqualTo("홈페이지 신청");
    }

    @Test
    @DisplayName("TEST-LETTER-029 AI 처리에 실패하면 무료 회원에게도 원문을 보낸다")
    void failedLetter() {
        Long noticeId = insertNotice("LETTER", null, "FAILED");

        assertThat(letterService.findLetter(freeId, noticeId).originalText()).isEqualTo("원문");
    }

    @Test
    @DisplayName("TEST-LETTER-030 다른 회원이 올린 알림장은 볼 수 없다")
    void othersMemo() {
        Long noticeId = insertNotice("MEMO", premiumId, "COMPLETED"); // 알림장 유형 값은 정해지면 바꾼다

        assertThat(letterService.findLetter(premiumId, noticeId).noticeId()).isEqualTo(noticeId);
        assertFails(ErrorCode.NOT_FOUND, () -> letterService.findLetter(freeId, noticeId));
    }

    @Test
    @DisplayName("TEST-LETTER-043 팔로우하지 않은 학교의 통신문은 볼 수 없다")
    void notFollowedSchool() {
        Long noticeId = insertCompletedLetter();

        assertFails(ErrorCode.NOT_FOUND, () -> letterService.findLetter(outsiderId, noticeId));
    }

    @Test
    @DisplayName("TEST-LETTER-024 실패한 통신문을 다시 시도하면 처리 대기 상태가 된다")
    void retryFailedLetter() {
        Long noticeId = insertNotice("LETTER", null, "FAILED");

        letterService.retryLetter(freeId, noticeId);

        assertThat(findStatus(noticeId)).isEqualTo("TEXT_READY");
    }

    @Test
    @DisplayName("TEST-LETTER-045 실패하지 않은 통신문은 다시 시도할 수 없다")
    void retryCompletedLetter() {
        Long noticeId = insertCompletedLetter();

        assertFails(ErrorCode.INVALID_REQUEST, () -> letterService.retryLetter(freeId, noticeId));
        assertThat(findStatus(noticeId)).isEqualTo("COMPLETED");
    }

    @Test
    @DisplayName("TEST-LETTER-046 다른 회원의 알림장은 다시 시도할 수 없다")
    void retryOthersMemo() {
        Long noticeId = insertNotice("DIARY", premiumId, "FAILED");

        assertFails(ErrorCode.NOT_FOUND, () -> letterService.retryLetter(freeId, noticeId));
        assertThat(findStatus(noticeId)).isEqualTo("FAILED");
    }

    private String findStatus(Long noticeId) {
        return jdbcTemplate.queryForObject(
                "SELECT processing_status FROM notices WHERE notice_id = ?", String.class, noticeId);
    }

    private Long insertCompletedLetter() {
        Long noticeId = insertNotice("LETTER", null, "COMPLETED");
        insert("INSERT INTO notice_ai_results (notice_id, title_vi, summary_ko, summary_vi, content_ko, content_vi, "
                + "analysis_data, processing_status) VALUES (?, 'Đăng ký trại', '요약', 'tóm tắt', '정리문', 'nội dung', ?, 'COMPLETED')",
                noticeId, """
                        {"category":"APPLICATION","dueDate":"2026-10-01","replyRequired":true,
                         "tasks":["회원가입","캠프 신청"],"tasksVi":["Đăng ký tài khoản","Đăng ký trại"],
                         "supplies":["필기구"],"suppliesVi":["Bút"],
                         "applicationMethod":"홈페이지 신청","applicationMethodVi":"Đăng ký trên trang web"}
                        """);
        return noticeId;
    }

    private Long insertNotice(String noticeType, Long uploaderId, String status) {
        return insert("INSERT INTO notices (school_id, uploader_id, notice_type, title, original_text, category, "
                + "due_date, is_reply_required, visibility, processing_status) "
                + "VALUES (?, ?, ?, '캠프 신청 안내', '원문', 'APPLICATION', '2026-10-01 23:59:00', TRUE, 'SCHOOL', ?)",
                schoolId, uploaderId, noticeType, status);
    }
}
