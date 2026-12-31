package backend.spring.melinkbackend.school.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.payment.service.PaymentService;
import backend.spring.melinkbackend.school.dto.SchoolFollowResponse;
import backend.spring.melinkbackend.school.dto.SchoolFollowerResponse;
import backend.spring.melinkbackend.school.mapper.SchoolMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 학교 팔로우·언팔로우·대표 학교 (FUNC-SCHOOL-005 ~ 014, REQ-SCH-002 ~ 004)
@Slf4j
@Service
@RequiredArgsConstructor
public class SchoolFollowService {

    private static final int FREE_MAX_FOLLOW_COUNT = 1;
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final SchoolMapper schoolMapper;
    private final PaymentService paymentService;

    @Transactional(readOnly = true)
    public List<SchoolFollowResponse> findAllFollows(Long memberId) {
        return schoolMapper.findAllFollowsByMemberId(memberId);
    }

    // 학교 팔로워 목록 (공개, 닉네임만)
    @Transactional(readOnly = true)
    public List<SchoolFollowerResponse> findFollowers(Long schoolId, int page) {
        validateSchoolExists(schoolId);
        int offset = Math.max(page, 0) * DEFAULT_PAGE_SIZE;
        return schoolMapper.findFollowersBySchoolId(schoolId, DEFAULT_PAGE_SIZE, offset);
    }

    // ===== 다른 패키지에서 쓰는 조회 (post·social·message·feed·letter·meal) =====

    // 같은 학교 팔로워만 글·댓글·쪽지를 쓸 수 있는지 확인할 때 사용
    @Transactional(readOnly = true)
    public boolean isFollowing(Long memberId, Long schoolId) {
        return schoolMapper.existsFollow(memberId, schoolId);
    }

    @Transactional(readOnly = true)
    public List<Long> findFollowSchoolIds(Long memberId) {
        return schoolMapper.findFollowSchoolIdsByMemberId(memberId);
    }

    // 회원이 직접 팔로우할 때 사용. 무료 회원은 1곳까지만 허용한다.
    @Transactional
    public void follow(Long memberId, Long schoolId) {
        schoolMapper.lockFollowsByMemberId(memberId);
        validateSchoolExists(schoolId);
        if (schoolMapper.existsFollow(memberId, schoolId)) {
            throw new BusinessException(ErrorCode.DUPLICATED, "이미 팔로우한 학교입니다.");
        }
        int followCount = schoolMapper.countFollowsByMemberId(memberId);
        if (followCount >= FREE_MAX_FOLLOW_COUNT && !paymentService.isPremiumMember(memberId)) {
            // 접근 제한 안내(REQ-PAY-010): 화면에서 이 코드를 보고 구독 안내(SCR-18)를 띄운다.
            throw new BusinessException(ErrorCode.PAID_ONLY, "무료 회원은 학교 1곳만 팔로우할 수 있습니다.");
        }
        // 첫 팔로우 학교는 자동으로 대표 학교가 된다.
        schoolMapper.saveFollow(memberId, schoolId, followCount == 0);
        log.info("학교 팔로우. memberId={}, schoolId={}", memberId, schoolId);
    }

    // 유료 회원이 자녀를 등록할 때 자녀 학교 자동 팔로우(REQ-MEM-015). 회원·자녀 담당 코드에서 호출한다.
    // 이미 팔로우 중이면 아무것도 하지 않는다.
    @Transactional
    public void followChildSchool(Long memberId, Long schoolId) {
        schoolMapper.lockFollowsByMemberId(memberId);
        if (schoolMapper.existsFollow(memberId, schoolId)) {
            return;
        }
        boolean firstFollow = schoolMapper.countFollowsByMemberId(memberId) == 0;
        schoolMapper.saveFollow(memberId, schoolId, firstFollow);
        log.info("자녀 학교 자동 팔로우. memberId={}, schoolId={}", memberId, schoolId);
    }

    // 대표 학교를 언팔로우하면 남은 학교 중 가장 먼저 팔로우한 곳을 대표로 넘긴다.
    @Transactional
    public void unfollow(Long memberId, Long schoolId) {
        schoolMapper.lockFollowsByMemberId(memberId);
        boolean wasRepresentative = schoolMapper.isRepresentative(memberId, schoolId);
        if (schoolMapper.deleteFollow(memberId, schoolId) == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "팔로우하지 않은 학교입니다.");
        }
        if (wasRepresentative) {
            Long nextSchoolId = schoolMapper.findEarliestFollowSchoolId(memberId);
            if (nextSchoolId != null) {
                schoolMapper.updateRepresentative(memberId, nextSchoolId);
            }
        }
        log.info("학교 언팔로우. memberId={}, schoolId={}", memberId, schoolId);
    }

    @Transactional
    public void changeRepresentative(Long memberId, Long schoolId) {
        schoolMapper.lockFollowsByMemberId(memberId);
        if (!schoolMapper.existsFollow(memberId, schoolId)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "팔로우한 학교만 대표 학교로 지정할 수 있습니다.");
        }
        // 대표 학교 UNIQUE 인덱스 충돌을 막기 위해 기존 대표를 먼저 해제한다.
        schoolMapper.clearRepresentative(memberId);
        schoolMapper.updateRepresentative(memberId, schoolId);
        log.info("대표 학교 변경. memberId={}, schoolId={}", memberId, schoolId);
    }

    // 구독 만료 처리(FUNC-PAYMENT-022)에서 호출: 대표 학교만 남기고 나머지 팔로우를 해제한다.
    // 대표 학교가 없으면 가장 먼저 팔로우한 학교를 남기고 대표로 지정한다.
    @Transactional
    public void keepOnlyRepresentative(Long memberId) {
        schoolMapper.lockFollowsByMemberId(memberId);
        List<SchoolFollowResponse> follows = schoolMapper.findAllFollowsByMemberId(memberId);
        if (follows.isEmpty()) {
            return;
        }
        Long keepSchoolId = follows.stream()
                .filter(SchoolFollowResponse::representative)
                .map(SchoolFollowResponse::schoolId)
                .findFirst()
                .orElseGet(() -> schoolMapper.findEarliestFollowSchoolId(memberId));
        schoolMapper.deleteFollowsExceptSchool(memberId, keepSchoolId);
        schoolMapper.updateRepresentative(memberId, keepSchoolId);
        log.info("구독 만료로 대표 학교만 남김. memberId={}, schoolId={}, 기존 팔로우={}곳", memberId, keepSchoolId, follows.size());
    }

    private void validateSchoolExists(Long schoolId) {
        if (!schoolMapper.existsSchoolById(schoolId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "존재하지 않는 학교입니다.");
        }
    }
}