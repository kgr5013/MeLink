package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.ai.dto.LetterCategory;
import backend.spring.melinkbackend.ai.dto.LetterListResponse;
import backend.spring.melinkbackend.ai.dto.LetterSort;
import backend.spring.melinkbackend.support.DbTestSupport;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class LetterListDbTest extends DbTestSupport {

    @Autowired
    private LetterService letterService;

    private Long memberId;
    private Long schoolId;
    private Long otherSchoolId;

    @BeforeEach
    void setUp() {
        memberId = insertMember("letter-user");
        schoolId = insertSchool("TEST-A", "테스트가람초등학교");
        otherSchoolId = insertSchool("TEST-B", "테스트나래초등학교");
        insertFollow(memberId, schoolId, true);
    }

    @Test
    @DisplayName("TEST-LETTER-025 팔로우한 학교의 신청 통신문만 마감 임박순으로 나온다")
    void filterAndSort() {
        LocalDateTime now = LocalDateTime.now();
        Long noDeadline = insertLetter(schoolId, "APPLICATION", null);
        Long later = insertLetter(schoolId, "APPLICATION", now.plusDays(5));
        Long soon = insertLetter(schoolId, "APPLICATION", now.plusDays(1));
        Long passed = insertLetter(schoolId, "APPLICATION", now.minusDays(1));
        insertLetter(schoolId, "EVENT", now.plusDays(1));
        insertLetter(otherSchoolId, "APPLICATION", now.plusDays(1));

        List<LetterListResponse> letters =
                letterService.findLetters(memberId, LetterCategory.APPLICATION, LetterSort.DEADLINE, 0);

        assertThat(letters)
                .extracting(LetterListResponse::noticeId)
                .containsExactly(soon, later, passed, noDeadline);
    }

    @Test
    @DisplayName("TEST-LETTER-026 다른 회원이 올린 알림장은 목록에 나오지 않는다")
    void hideOthersMemo() {
        Long other = insertMember("letter-other");
        insertFollow(other, schoolId, true);
        insertMemo(other);
        Long mine = insertMemo(memberId);

        assertThat(letterService.findLetters(memberId, null, LetterSort.LATEST, 0))
                .extracting(LetterListResponse::noticeId)
                .containsExactly(mine);
    }

    @Test
    @DisplayName("TEST-LETTER-042 회신 필요 여부는 유료 회원에게만 보낸다")
    void replyRequiredOnlyForPremium() {
        insertLetter(schoolId, "REPLY", null);
        Long premiumId = insertMember("letter-premium");
        insertFollow(premiumId, schoolId, true);
        makePremium(premiumId);

        assertThat(findFirst(memberId).replyRequired()).isNull();
        assertThat(findFirst(premiumId).replyRequired()).isTrue();
    }

    private LetterListResponse findFirst(Long id) {
        return letterService.findLetters(id, null, LetterSort.LATEST, 0).getFirst();
    }

    private Long insertLetter(Long letterSchoolId, String category, LocalDateTime dueDate) {
        return insert("INSERT INTO notices (school_id, notice_type, title, category, due_date, is_reply_required, "
                        + "visibility, processing_status) VALUES (?, 'LETTER', '제목', ?, ?, TRUE, 'SCHOOL', 'COMPLETED')",
                letterSchoolId, category, dueDate);
    }

    // 알림장 유형 값은 정해지면 바꾼다
    private Long insertMemo(Long uploaderId) {
        return insert("INSERT INTO notices (school_id, uploader_id, notice_type, title, visibility, processing_status) "
                + "VALUES (?, ?, 'MEMO', '알림장', 'PRIVATE', 'COMPLETED')", schoolId, uploaderId);
    }
}
