package backend.spring.melinkbackend.alarm;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.alarm.service.AlarmScheduleService;
import backend.spring.melinkbackend.support.DbTestSupport;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class AlarmDeadlineDbTest extends DbTestSupport {

    // 알림 생성 시각(created_at)과 비교하므로 실제 오늘 날짜를 쓴다.
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Seoul"));

    @Autowired
    private AlarmScheduleService alarmScheduleService;

    private Long freeId;
    private Long premiumId;
    private Long schoolId;

    @BeforeEach
    void setUp() {
        freeId = insertMember("alarm-free");
        premiumId = insertMember("alarm-premium");
        makePremium(premiumId);
        schoolId = insertSchool("TEST-ALARM", "테스트알림초등학교");
        insertFollow(freeId, schoolId, true);
        insertFollow(premiumId, schoolId, true);
    }

    @Test
    @DisplayName("무료 회원은 할 일이 없어도 가정통신문 마감 D-1 알림을 한 번만 받는다")
    void freeMemberGetsD1Once() {
        Long noticeId = insertNotice("SCHOOL", 1, null);
        insertTask(premiumId, noticeId, 1, false);

        alarmScheduleService.sendDeadlineAlarms(TODAY);
        alarmScheduleService.sendDeadlineAlarms(TODAY);

        assertThat(count("SELECT COUNT(*) FROM notifications WHERE member_id = ? AND notification_type = 'DEADLINE' "
                + "AND related_type = 'LETTER' AND related_id = ?", freeId, noticeId)).isEqualTo(1);
        // 유료 회원은 지금처럼 할 일 알림만 받는다.
        assertThat(deadlineAlarms(premiumId)).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM notifications WHERE member_id = ? AND related_type = 'TASK'",
                premiumId)).isEqualTo(1);
    }

    @Test
    @DisplayName("무료 회원에게 D-3 알림은 가지 않는다")
    void freeMemberHasNoD3() {
        Long noticeId = insertNotice("SCHOOL", 3, null);
        insertTask(premiumId, noticeId, 3, false);

        alarmScheduleService.sendDeadlineAlarms(TODAY);

        assertThat(deadlineAlarms(freeId)).isZero();
        assertThat(deadlineAlarms(premiumId)).isEqualTo(1);
    }

    @Test
    @DisplayName("팔로우하지 않은 학교, 다른 사람의 알림장, 이미 완료한 할 일은 알리지 않는다")
    void excludesOthers() {
        Long strangerId = insertMember("alarm-stranger");
        insertNotice("PRIVATE", 1, premiumId);
        Long doneId = insertNotice("SCHOOL", 1, null);
        insertTask(freeId, doneId, 1, true);

        alarmScheduleService.sendDeadlineAlarms(TODAY);

        assertThat(deadlineAlarms(freeId)).isZero();
        assertThat(deadlineAlarms(strangerId)).isZero();
    }

    private Long insertNotice(String visibility, int daysLeft, Long uploaderId) {
        return insert("INSERT INTO notices (school_id, uploader_id, notice_type, title, due_date, visibility, "
                        + "processing_status) VALUES (?, ?, ?, '마감 테스트', ?, ?, 'COMPLETED')",
                schoolId, uploaderId, "PRIVATE".equals(visibility) ? "DIARY" : "LETTER",
                TODAY.plusDays(daysLeft).atTime(23, 59), visibility);
    }

    private void insertTask(Long memberId, Long noticeId, int daysLeft, boolean completed) {
        insert("INSERT INTO tasks (member_id, notice_id, task_title, due_date, is_completed) VALUES (?, ?, '할 일', ?, ?)",
                memberId, noticeId, TODAY.plusDays(daysLeft).atTime(23, 59), completed);
    }

    private int deadlineAlarms(Long memberId) {
        return count("SELECT COUNT(*) FROM notifications WHERE member_id = ? AND notification_type = 'DEADLINE'",
                memberId);
    }
}
