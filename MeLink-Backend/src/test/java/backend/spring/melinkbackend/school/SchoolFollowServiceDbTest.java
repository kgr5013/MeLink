package backend.spring.melinkbackend.school;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.school.client.NeisSchoolClient;
import backend.spring.melinkbackend.school.domain.School;
import backend.spring.melinkbackend.school.dto.SchoolFollowResponse;
import backend.spring.melinkbackend.school.dto.SchoolResponse;
import backend.spring.melinkbackend.school.service.SchoolFollowService;
import backend.spring.melinkbackend.school.service.SchoolService;
import backend.spring.melinkbackend.support.DbTestSupport;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class SchoolFollowServiceDbTest extends DbTestSupport {

    @Autowired
    private SchoolService schoolService;

    @Autowired
    private SchoolFollowService schoolFollowService;

    // 나이스 API는 부르지 않고 정해 둔 응답을 쓴다.
    @MockitoBean
    private NeisSchoolClient neisSchoolClient;

    private Long memberId;
    private Long schoolA;
    private Long schoolB;

    @BeforeEach
    void setUp() {
        memberId = insertMember("follow-user");
        schoolA = insertSchool("TEST-A", "테스트가람초등학교");
        schoolB = insertSchool("TEST-B", "테스트나래초등학교");
    }

    @Test
    @DisplayName("TEST-SCHOOL-001 나이스에서 받은 학교 목록을 저장한다")
    void syncSchools() {
        given(neisSchoolClient.fetchSupportedSchools()).willReturn(List.of(
                School.fromNeis("TEST-N1", "J10", "테스트동탄초등학교", "초등학교", "경기도 화성시", "HWASEONG")));

        assertThat(schoolService.syncSchools()).isEqualTo(1);
        schoolService.syncSchools(); // 다시 받아도 중복되지 않는다

        assertThat(count("SELECT COUNT(*) FROM schools WHERE school_code = 'TEST-N1'")).isEqualTo(1);
    }

    @Test
    @DisplayName("TEST-SCHOOL-002 비회원이 학교 이름 일부로 검색한다")
    void searchSchools() {
        assertThat(schoolService.searchSchools("테스트가람", null, 0, null))
                .extracting(SchoolResponse::schoolId)
                .containsExactly(schoolA);
    }

    @Test
    @DisplayName("TEST-SCHOOL-004 무료 회원의 첫 팔로우는 저장된다")
    void firstFollow() {
        schoolFollowService.follow(memberId, schoolA);

        assertThat(schoolFollowService.isFollowing(memberId, schoolA)).isTrue();
    }

    @Test
    @DisplayName("TEST-SCHOOL-005 무료 회원의 두 번째 팔로우는 거부된다")
    void freeMemberSecondFollow() {
        schoolFollowService.follow(memberId, schoolA);

        assertFails(ErrorCode.PAID_ONLY, () -> schoolFollowService.follow(memberId, schoolB));
        assertThat(schoolFollowService.isFollowing(memberId, schoolB)).isFalse();
    }

    @Test
    @DisplayName("TEST-SCHOOL-006 유료 회원은 두 번째 학교도 팔로우한다")
    void premiumMemberSecondFollow() {
        makePremium(memberId);
        schoolFollowService.follow(memberId, schoolA);

        schoolFollowService.follow(memberId, schoolB);

        assertThat(schoolFollowService.findFollowSchoolIds(memberId)).containsExactlyInAnyOrder(schoolA, schoolB);
    }

    @Test
    @DisplayName("TEST-SCHOOL-008 언팔로우하면 팔로우 관계가 삭제된다")
    void unfollow() {
        schoolFollowService.follow(memberId, schoolA);

        schoolFollowService.unfollow(memberId, schoolA);

        assertThat(schoolFollowService.findFollowSchoolIds(memberId)).isEmpty();
    }

    @Test
    @DisplayName("TEST-SCHOOL-009 본인이 팔로우한 학교만 조회된다")
    void findMyFollows() {
        insertFollow(memberId, schoolA, true);
        insertFollow(insertMember("follow-other"), schoolB, true);

        assertThat(schoolFollowService.findAllFollows(memberId))
                .extracting(SchoolFollowResponse::schoolId)
                .containsExactly(schoolA);
    }

    @Test
    @DisplayName("TEST-SCHOOL-010 대표 학교를 바꾸면 기존 지정은 해제된다")
    void changeRepresentative() {
        insertFollow(memberId, schoolA, true);
        insertFollow(memberId, schoolB, false);

        schoolFollowService.changeRepresentative(memberId, schoolB);

        assertThat(findRepresentatives()).containsExactly(schoolB);
    }

    @Test
    @DisplayName("TEST-SCHOOL-011 팔로우하지 않은 학교는 대표로 지정할 수 없다")
    void changeRepresentativeToNotFollowed() {
        insertFollow(memberId, schoolA, true);

        assertThatThrownBy(() -> schoolFollowService.changeRepresentative(memberId, schoolB))
                .isInstanceOf(BusinessException.class);
        assertThat(findRepresentatives()).containsExactly(schoolA);
    }

    private List<Long> findRepresentatives() {
        return schoolFollowService.findAllFollows(memberId).stream()
                .filter(SchoolFollowResponse::representative)
                .map(SchoolFollowResponse::schoolId)
                .toList();
    }
}
