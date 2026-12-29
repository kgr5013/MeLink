package backend.spring.melinkbackend.admin;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.admin.dto.ModerationDto.Review;
import backend.spring.melinkbackend.admin.service.ModerationService;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.support.DbTestSupport;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ReviewStatusDbTest extends DbTestSupport {

    @Autowired
    private ModerationService moderationService;

    @Test
    @DisplayName("TEST-ADMIN-007 통신문을 검수 대기·신고 있음·검수 완료로 나눠 조회한다")
    void notices() {
        Long adminId = insertMember("review-admin");
        Long schoolId = insertSchool("TEST-REVIEW", "테스트검수초등학교");
        Long waiting = insertNotice(schoolId);
        Long done = insertNotice(schoolId);
        report(adminId, "NOTICE", waiting);
        moderationService.review(adminId, "NOTICE", done);

        assertThat(ids("NOTICE", "WAITING")).contains(waiting).doesNotContain(done);
        assertThat(ids("NOTICE", "REPORTED")).contains(waiting).doesNotContain(done);
        assertThat(ids("NOTICE", "DONE")).contains(done).doesNotContain(waiting);
        assertThat(ids("NOTICE", "")).contains(waiting, done);
    }

    @Test
    @DisplayName("TEST-ADMIN-007 급식 메뉴도 상태별로 나눠 조회한다")
    void meals() {
        Long adminId = insertMember("review-admin");
        Long schoolId = insertSchool("TEST-REVIEW", "테스트검수초등학교");
        Long mealId = insert("INSERT INTO school_meals (school_id, meal_date, meal_type) VALUES (?, '2090-01-10', 'LUNCH')", schoolId);
        Long waiting = insertMenu(mealId, "검수대기메뉴");
        Long done = insertMenu(mealId, "검수완료메뉴");
        report(adminId, "MEAL_ITEM", waiting);
        moderationService.review(adminId, "MEAL_ITEM", done);

        assertThat(ids("MEAL_ITEM", "WAITING")).contains(waiting).doesNotContain(done);
        assertThat(ids("MEAL_ITEM", "REPORTED")).contains(waiting).doesNotContain(done);
        assertThat(ids("MEAL_ITEM", "DONE")).contains(done).doesNotContain(waiting);
    }

    @Test
    @DisplayName("정해지지 않은 상태 값은 거부한다")
    void unknownStatus() {
        assertFails(ErrorCode.INVALID_REQUEST, () -> moderationService.reviews("NOTICE", null, "OTHER", 0));
    }

    private List<Long> ids(String type, String status) {
        return moderationService.reviews(type, null, status, 0).items().stream().map(Review::id).toList();
    }

    private Long insertNotice(Long schoolId) {
        Long noticeId = insert("INSERT INTO notices (school_id, notice_type, title, visibility, processing_status) "
                + "VALUES (?, 'LETTER', '검수 테스트', 'SCHOOL', 'COMPLETED')", schoolId);
        insert("INSERT INTO notice_ai_results (notice_id, summary_ko, content_ko, processing_status) "
                + "VALUES (?, '요약', '정리', 'COMPLETED')", noticeId);
        return noticeId;
    }

    private Long insertMenu(Long mealId, String name) {
        return insert("INSERT INTO meal_items (meal_id, menu_name_ko, menu_name_vi) VALUES (?, ?, 'vi')", mealId, name);
    }

    private void report(Long memberId, String type, Long targetId) {
        insert("INSERT INTO reports (reporter_id, target_type, target_id, report_reason, status) "
                + "VALUES (?, ?, ?, 'WRONG_TRANSLATION', 'PENDING')", memberId, type, targetId);
    }
}
