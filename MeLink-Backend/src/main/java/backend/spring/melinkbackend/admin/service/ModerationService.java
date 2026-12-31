package backend.spring.melinkbackend.admin.service;

import backend.spring.melinkbackend.admin.dto.ModerationDto.*;
import backend.spring.melinkbackend.admin.mapper.ModerationMapper;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.post.service.PostService;
import backend.spring.melinkbackend.social.service.CommentService;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static backend.spring.melinkbackend.common.exception.ErrorCode.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ModerationService {
    private static final Set<String> PUBLIC_TYPES = Set.of("POST", "COMMENT");
    private static final Set<String> REVIEW_TYPES = Set.of("NOTICE", "MEAL_ITEM");
    // 검수 대기 · 처리 안 된 신고 있음 · 검수 완료 (빈 값은 전체)
    private static final Set<String> REVIEW_STATUSES = Set.of("", "WAITING", "REPORTED", "DONE");
    private static final int SIZE = 20;
    private static final int MAX_MENU_NAME = 150;
    private final ModerationMapper mapper;
    private final PostService posts;
    private final CommentService comments;

    public Page<Review> reviews(String type, Long id, String status, int page) {
        if (!REVIEW_TYPES.contains(type) || !REVIEW_STATUSES.contains(status) || id != null && id <= 0) {
            throw new BusinessException(INVALID_REQUEST);
        }
        return page(mapper.reviews(type, id, status, offset(page), false));
    }

    @Transactional
    public void review(long adminId, String type, long id) {
        if (!REVIEW_TYPES.contains(type) || id <= 0) throw new BusinessException(INVALID_REQUEST);
        var rows = mapper.reviews(type, id, "", 0, true);
        if (rows.isEmpty()) throw new BusinessException(NOT_FOUND);
        if (rows.getFirst().reviewedAt() != null) return;
        if ("NOTICE".equals(type) && mapper.markReviewed(id, adminId) != 1) throw new BusinessException(INVALID_REQUEST);
        mapper.log(adminId, type, id, null, "REVIEW");
        log.info("관리자 검수 완료. adminId={}, type={}, targetId={}", adminId, type, id);
    }

    // 수정한 내용은 관리자가 확인한 것이므로 검수 완료로 함께 기록한다.
    @Transactional
    public void editReview(long adminId, String type, long id, ReviewEdit edit) {
        if (!REVIEW_TYPES.contains(type) || id <= 0) throw new BusinessException(INVALID_REQUEST);
        var rows = mapper.reviews(type, id, "", 0, true);
        if (rows.isEmpty()) throw new BusinessException(NOT_FOUND);
        Review before = rows.getFirst();
        ReviewEdit after = new ReviewEdit(
                edited(before.titleVi(), edit.titleVi()),
                edited(before.summaryKo(), edit.summaryKo()),
                edited(before.summaryVi(), edit.summaryVi()),
                edited(before.contentKo(), edit.contentKo()),
                edited(before.contentVi(), edit.contentVi()));
        if ("NOTICE".equals(type)) {
            mapper.editNotice(id, adminId, after);
        } else {
            if (after.titleVi() != null && after.titleVi().length() > MAX_MENU_NAME) {
                throw new BusinessException(INVALID_REQUEST, "메뉴 이름은 150자까지 쓸 수 있습니다.");
            }
            // 메뉴 번역은 이름 단위로 재사용되므로 같은 이름의 메뉴를 모두 고친다.
            mapper.editMenu(before.title(), after);
        }
        mapper.log(adminId, type, id, null, "EDIT");
        log.info("관리자 내용 수정. adminId={}, type={}, targetId={}", adminId, type, id);
    }

    // 있던 내용을 실수로 비우지 못하게 한다. 원래 없던 칸은 비워 둘 수 있다.
    private String edited(String before, String after) {
        if (after != null && !after.isBlank()) return after.strip();
        if (before != null && !before.isBlank()) {
            throw new BusinessException(INVALID_REQUEST, "원래 있던 내용은 비워 둘 수 없습니다.");
        }
        return null;
    }

    public List<School> schools() {
        return mapper.schools();
    }

    private int offset(int page) {
        if (page < 0 || page > Integer.MAX_VALUE / SIZE) throw new BusinessException(INVALID_REQUEST);
        return page * SIZE;
    }

    private <T> Page<T> page(List<T> rows) {
        return new Page<>(rows.stream().limit(SIZE).toList(), rows.size() > SIZE);
    }

    public Page<Content> search(String type, String keyword, Long schoolId, int page) {
        if (!PUBLIC_TYPES.contains(type) || keyword.length() > 100 || schoolId != null && schoolId < 1) {
            throw new BusinessException(INVALID_REQUEST);
        }
        return page(mapper.search(type, keyword.strip(), schoolId, offset(page)));
    }

    public Page<Report> reports(String type, String status, int page) {
        if (type.length() > 30 || status.length() > 30) throw new BusinessException(INVALID_REQUEST);
        return page(mapper.reports(type, status, offset(page)));
    }

    private Report requireReport(long id, boolean lock) {
        Report report = mapper.report(id, lock);
        if (report == null) throw new BusinessException(NOT_FOUND);
        return report;
    }

    public Detail detail(long id) {
        Report report = requireReport(id, false);
        String type = report.targetType();
        boolean review = REVIEW_TYPES.contains(type);
        Content original = mapper.original(type, report.targetId(), false);
        boolean canHide = !review && original != null && !original.hidden() && report.processedAt() == null;
        return new Detail(report, original, canHide, review);
    }

    @Transactional
    public void remove(long adminId, String type, long id) {
        if (!PUBLIC_TYPES.contains(type)) throw new BusinessException(INVALID_REQUEST);
        hide(type, id);
        mapper.log(adminId, type, id, null, "HIDE");
        log.info("관리자 숨김 처리. adminId={}, type={}, targetId={}", adminId, type, id);
    }

    @Transactional
    public void resolve(long adminId, long reportId, boolean hide) {
        // 요청 본문으로 대상 ID를 받지 않는다. 신고에 연결된 원본만 처리한다.
        Report report = requireReport(reportId, true);
        if (report.processedAt() != null || "RESOLVED".equals(report.status())) {
            throw new BusinessException(DUPLICATED, "이미 처리된 신고입니다.");
        }
        if (hide) hide(report.targetType(), report.targetId());
        if (mapper.resolve(reportId, adminId) != 1) throw new BusinessException(DUPLICATED);
        mapper.log(adminId, report.targetType(), report.targetId(), reportId, hide ? "HIDE" : "RESOLVE");
        log.info("관리자 신고 처리. adminId={}, reportId={}, 숨김={}", adminId, reportId, hide);
    }

    private void hide(String type, long id) {
        if (!PUBLIC_TYPES.contains(type) && !"MESSAGE".equals(type)) throw new BusinessException(INVALID_REQUEST);
        Content target = mapper.original(type, id, true);
        if (target == null || target.hidden()) {
            throw new BusinessException(NOT_FOUND, "이미 삭제되었거나 없는 대상입니다.");
        }
        switch (type) {
            case "POST" -> posts.deletePostByAdmin(id);
            case "COMMENT" -> comments.deleteCommentByAdmin(id);
            case "MESSAGE" -> {
                if (mapper.hideMessage(id) != 1) throw new BusinessException(NOT_FOUND);
            }
            default -> throw new BusinessException(INVALID_REQUEST);
        }
    }
}
