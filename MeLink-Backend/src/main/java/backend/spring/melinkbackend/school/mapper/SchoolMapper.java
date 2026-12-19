package backend.spring.melinkbackend.school.mapper;

import backend.spring.melinkbackend.school.dto.SchoolFollowResponse;
import backend.spring.melinkbackend.school.dto.SchoolFollowerResponse;
import backend.spring.melinkbackend.school.dto.SchoolResponse;
import backend.spring.melinkbackend.school.domain.School;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SchoolMapper {

    // ===== 학교 =====
    List<SchoolResponse> searchSchools(@Param("keyword") String keyword,
                                       @Param("memberId") Long memberId,
                                       @Param("limit") int limit,
                                       @Param("offset") int offset);

    int countSearchSchools(@Param("keyword") String keyword);

    SchoolResponse findSchoolById(@Param("schoolId") Long schoolId, @Param("memberId") Long memberId);

    boolean existsSchoolById(@Param("schoolId") Long schoolId);

    int upsertSchools(@Param("rows") List<School> rows);

    // ===== 팔로우 =====
    List<SchoolFollowResponse> findAllFollowsByMemberId(@Param("memberId") Long memberId);

    List<SchoolFollowerResponse> findFollowersBySchoolId(@Param("schoolId") Long schoolId,
                                                         @Param("limit") int limit,
                                                         @Param("offset") int offset);

    List<Long> findFollowSchoolIdsByMemberId(@Param("memberId") Long memberId);

    int countFollowsByMemberId(@Param("memberId") Long memberId);

    boolean existsFollow(@Param("memberId") Long memberId, @Param("schoolId") Long schoolId);

    boolean isRepresentative(@Param("memberId") Long memberId, @Param("schoolId") Long schoolId);

    void saveFollow(@Param("memberId") Long memberId,
                    @Param("schoolId") Long schoolId,
                    @Param("representative") boolean representative);

    int deleteFollow(@Param("memberId") Long memberId, @Param("schoolId") Long schoolId);

    void clearRepresentative(@Param("memberId") Long memberId);

    int updateRepresentative(@Param("memberId") Long memberId, @Param("schoolId") Long schoolId);

    Long findEarliestFollowSchoolId(@Param("memberId") Long memberId);

    int deleteFollowsExceptSchool(@Param("memberId") Long memberId, @Param("schoolId") Long schoolId);

    // 같은 회원의 팔로우 변경을 직렬화한다 (팔로우가 0건이어도 인덱스 범위 잠금으로 동시 INSERT를 막음).
    List<Long> lockFollowsByMemberId(@Param("memberId") Long memberId);

    // TODO(결제 담당): payment 패키지 Service에 유료 회원 판별 메서드가 생기면 그쪽 호출로 바꾸고 이 쿼리는 삭제.
    // trg_children_free_limit 트리거와 같은 기준이다.
    boolean isPremiumMember(@Param("memberId") Long memberId);
}