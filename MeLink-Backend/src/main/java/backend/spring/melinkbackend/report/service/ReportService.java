package backend.spring.melinkbackend.report.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.report.domain.Report;
import backend.spring.melinkbackend.report.dto.ReportCreateRequest;
import backend.spring.melinkbackend.report.mapper.ReportMapper;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 신고 접수 (FUNC-REPORT-001 ~ 003, REQ-REP-001 ~ 004). 신고 처리는 admin 패키지에서 한다.
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    // 관리자 화면(SCR-22)의 "미처리" 상태
    private static final String STATUS_PENDING = "PENDING";

    private static final Set<String> CONTENT_TYPES = Set.of("POST", "COMMENT", "MESSAGE");
    private static final Set<String> CONTENT_REASONS = Set.of("SPAM", "ABUSE", "PERSONAL_INFO", "INAPPROPRIATE", "ETC");

    // 정리문·메뉴 설명은 내용이 아니라 오류를 신고한다.
    private static final Set<String> ERROR_TYPES = Set.of("NOTICE", "MEAL_ITEM");
    private static final Set<String> ERROR_REASONS = Set.of("WRONG_CONTENT", "WRONG_TRANSLATION", "ETC");

    private final ReportMapper reportMapper;

    @Transactional
    public Long createReport(Long memberId, ReportCreateRequest request) {
        validateReason(request.targetType(), request.reason());

        Long writerId = reportMapper.findTargetWriterId(request.targetType(), request.targetId(), memberId);
        if (writerId == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "이미 삭제됐거나 없는 내용이라 신고할 수 없습니다.");
        }
        if (writerId.equals(memberId)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "내가 쓴 내용은 신고할 수 없습니다.");
        }

        String content = request.content() == null || request.content().isBlank() ? null : request.content().trim();
        Report report = new Report(memberId, request.targetType(), request.targetId(), request.reason(), content, STATUS_PENDING);
        try {
            reportMapper.saveReport(report);
        } catch (DuplicateKeyException e) {
            // 같은 회원·같은 대상은 DB UNIQUE(uq_reports_reporter_id_target)가 막는다.
            throw new BusinessException(ErrorCode.DUPLICATED, "이미 신고한 내용입니다.");
        }
        log.info("신고 접수. reportId={}, memberId={}, type={}, targetId={}, reason={}",
                report.getReportId(), memberId, request.targetType(), request.targetId(), request.reason());
        return report.getReportId();
    }

    private void validateReason(String targetType, String reason) {
        boolean valid = (CONTENT_TYPES.contains(targetType) && CONTENT_REASONS.contains(reason))
                || (ERROR_TYPES.contains(targetType) && ERROR_REASONS.contains(reason));
        if (!valid) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "신고 대상이나 사유가 올바르지 않습니다.");
        }
    }
}