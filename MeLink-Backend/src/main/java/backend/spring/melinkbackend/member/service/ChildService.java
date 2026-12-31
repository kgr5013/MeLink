package backend.spring.melinkbackend.member.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.member.dto.ChildRequest;
import backend.spring.melinkbackend.member.dto.ChildResponse;
import backend.spring.melinkbackend.member.mapper.ChildMapper;
import backend.spring.melinkbackend.school.service.SchoolFollowService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static backend.spring.melinkbackend.common.exception.ErrorCode.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChildService {
    private final ChildMapper children;
    private final ProfileService profiles;
    private final SchoolFollowService follows;

    public record Family(boolean premium, List<ChildResponse> children) {}

    @Transactional(readOnly = true)
    public Family findAll(long memberId) {
        return new Family(profiles.premium(memberId), children.findAll(memberId));
    }

    @Transactional
    public Family save(long memberId, Long childId, ChildRequest input) {
        // 첫 자녀를 동시에 등록하는 요청도 보호자 단위로 직렬화한다.
        if (children.lockMember(memberId) == null) throw new BusinessException(UNAUTHORIZED);
        Family family = findAll(memberId);
        if (childId == null && !family.premium() && !family.children().isEmpty()) {
            throw new BusinessException(PAID_ONLY, "무료 회원은 자녀 1명만 등록할 수 있습니다.");
        }
        if (childId != null && family.children().stream().noneMatch(c -> c.childId() == childId)) {
            throw new BusinessException(NOT_FOUND);
        }
        if (!children.supported(input.schoolId())) {
            throw new BusinessException(INVALID_REQUEST, "화성시 학교 목록에서 선택해 주세요.");
        }
        var child = new ChildRequest(input.childName().strip(), input.schoolId(), input.grade());
        if (childId == null) {
            children.insert(memberId, child);
        } else {
            children.update(memberId, childId, child);
        }
        log.info("자녀 정보 {} 완료. memberId={}, schoolId={}", childId == null ? "등록" : "수정", memberId, child.schoolId());
        boolean newSchool = childId == null || family.children().stream()
                .anyMatch(c -> c.childId() == childId && c.schoolId() != child.schoolId());
        if (family.premium() && newSchool) follows.followChildSchool(memberId, child.schoolId());
        return new Family(family.premium(), children.findAll(memberId));
    }
}
