package backend.spring.melinkbackend.ai.service;

import backend.spring.melinkbackend.ai.domain.NoticeProcessingStatus;
import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.LetterCategory;
import backend.spring.melinkbackend.ai.dto.LetterCompareResponse;
import backend.spring.melinkbackend.ai.dto.LetterDetailResponse;
import backend.spring.melinkbackend.ai.dto.LetterDetailRow;
import backend.spring.melinkbackend.ai.dto.LetterListResponse;
import backend.spring.melinkbackend.ai.dto.LetterSort;
import backend.spring.melinkbackend.ai.mapper.LetterMapper;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.school.mapper.SchoolMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LetterServiceImpl implements LetterService {
    private static final int PAGE_SIZE = 20;

    private final LetterMapper letterMapper;
    private final SchoolMapper schoolMapper;
    private final JsonMapper jsonMapper;

    @Override
    @Transactional(readOnly = true)
    public List<LetterListResponse> findLetters(Long memberId, LetterCategory category, LetterSort sort, int page) {
        String categoryName = category == null ? null : category.name();
        int offset = Math.max(page, 0) * PAGE_SIZE;

        return letterMapper.findLetters(
                memberId,
                schoolMapper.isPremiumMember(memberId),
                categoryName,
                sort.name(),
                PAGE_SIZE,
                offset
        );
    }

    // 유료 전용 내용은 화면에서 가리지 않고 여기서 빼고 보낸다.
    @Override
    @Transactional(readOnly = true)
    public LetterDetailResponse findLetter(Long memberId, Long noticeId) {
        LetterDetailRow row = letterMapper.findLetter(memberId, noticeId);
        if (row == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "볼 수 없는 가정통신문입니다.");
        }

        boolean premium = schoolMapper.isPremiumMember(memberId);
        boolean failed = NoticeProcessingStatus.FAILED.name().equals(row.processingStatus());
        LetterAnalysis analysis = premium && row.analysisData() != null
                ? jsonMapper.readValue(row.analysisData(), LetterAnalysis.class)
                : null;

        return new LetterDetailResponse(
                row.noticeId(),
                row.schoolId(),
                row.schoolName(),
                row.noticeType(),
                row.title(),
                row.titleVi(),
                row.category(),
                row.dueDate(),
                row.summaryKo(),
                row.summaryVi(),
                row.processingStatus(),
                row.publishedAt(),
                premium,
                premium ? row.replyRequired() : null,
                premium ? row.contentKo() : null,
                premium ? row.contentVi() : null,
                analysis == null ? null : analysis.tasks(),
                analysis == null ? null : analysis.tasksVi(),
                analysis == null ? null : analysis.supplies(),
                analysis == null ? null : analysis.suppliesVi(),
                analysis == null ? null : analysis.applicationMethod(),
                analysis == null ? null : analysis.applicationMethodVi(),
                failed ? row.originalText() : null);
    }

    // 원문·정리문 비교 (유료 전용). 정리가 끝난 통신문만 비교할 수 있다.
    @Override
    @Transactional(readOnly = true)
    public LetterCompareResponse compareLetter(Long memberId, Long noticeId) {
        LetterDetailRow row = letterMapper.findLetter(memberId, noticeId);
        if (row == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "볼 수 없는 가정통신문입니다.");
        }
        if (!schoolMapper.isPremiumMember(memberId)) {
            throw new BusinessException(ErrorCode.PAID_ONLY, "원문 비교는 유료 회원만 이용할 수 있습니다.");
        }
        if (!NoticeProcessingStatus.COMPLETED.name().equals(row.processingStatus())) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "아직 정리가 끝나지 않은 가정통신문입니다.");
        }

        return new LetterCompareResponse(row.noticeId(), row.originalText(), row.contentKo(), row.contentVi());
    }

    @Override
    @Transactional
    public void retryLetter(Long memberId, Long noticeId) {
        if (letterMapper.findLetter(memberId, noticeId) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "볼 수 없는 가정통신문입니다.");
        }

        if (letterMapper.retryLetter(noticeId) == 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "다시 시도할 수 없는 상태입니다.");
        }
        log.info("가정통신문 다시 정리 요청. memberId={}, noticeId={}", memberId, noticeId);
    }
}
