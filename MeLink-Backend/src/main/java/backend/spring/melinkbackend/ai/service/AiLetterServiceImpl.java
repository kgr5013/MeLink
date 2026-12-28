package backend.spring.melinkbackend.ai.service;

import backend.spring.melinkbackend.ai.client.GeminiClient;
import backend.spring.melinkbackend.ai.domain.AiProcessingStatus;
import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.LetterCategory;
import backend.spring.melinkbackend.ai.dto.LetterExtraction;
import backend.spring.melinkbackend.ai.dto.LetterSummary;
import backend.spring.melinkbackend.ai.mapper.AiMapper;
import backend.spring.melinkbackend.alarm.service.AlarmNotifyService;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiLetterServiceImpl implements AiLetterService {

    // 할 일·마감일 추출 (FUNC-LETTER-016~020)
    private static final String EXTRACTION_PROMPT = """
            너는 초등학교 가정통신문을 학부모가 할 일 중심으로 정리하는 도우미다.
            통신문에 적힌 내용만 사용하고, 적혀 있지 않은 내용은 지어내지 않는다.

            - category: 신청, 회신, 동의, 행사, 안내 중 하나만 쓴다.
              학부모가 무언가를 신청해야 하면 신청, 회신서를 내야 하면 회신, 동의서를 내야 하면 동의,
              행사 참석·일정 안내면 행사, 그 밖에는 안내.
            - dueDate: 학부모가 해야 할 일의 마감일을 yyyy-MM-dd 형식으로 쓴다.
              연도가 없으면 게시일을 기준으로 정한다. 마감일이 없으면 null.
            - replyRequired: 회신서나 동의서를 학교에 제출해야 하면 true, 아니면 false.
            - tasks: 학부모가 할 일을 순서대로, 한 항목에 한 가지씩 30자 이내로 쓴다.
            - tasksVi: tasks를 쉬운 베트남어로 옮긴다. tasks와 순서와 개수가 똑같아야 한다.
            - supplies: 준비물. 없으면 빈 목록.
            - suppliesVi: supplies를 베트남어로 옮긴다. supplies와 순서와 개수가 똑같아야 한다.
            - applicationMethod: 신청·제출 방법을 한 문장으로 쓴다. 없으면 null.
            - applicationMethodVi: applicationMethod를 쉬운 베트남어 한 문장으로 옮긴다. 없으면 null
              선착순은 "theo thứ tự đăng ký, đến khi hết chỗ"로 쓴다.
            - 베트남어로 옮길 때 한국어에 없는 말(계절, 장소 등)을 덧붙이지 않는다.
              캠프는 "trại"로 쓴다. "trại hè"(여름 캠프)는 한국어에 여름이 있을 때만 쓴다.
            """;

    // 한 줄 요약·정리문 (FUNC-LETTER-023~025)
    private static final String SUMMARY_PROMPT = """
            너는 초등학교 가정통신문을 베트남 출신 학부모가 이해하기 쉽게 정리하는 도우미다.
            통신문에 적힌 내용만 사용하고, 적혀 있지 않은 내용은 지어내지 않는다.
            xxx로 가려진 부분은 그대로 둔다.

            - titleVi: 통신문 제목을 자연스러운 베트남어로 옮긴다.
            - summaryKo: 학부모가 꼭 알아야 할 핵심을 한국어 한 문장으로 쓴다.
            - summaryVi: summaryKo와 같은 내용을 베트남어 한 문장으로 쓴다.
            - contentKo: 학부모용 정리문을 한국어로 쓴다.
              아래 항목 중 통신문에 있는 것만, 한 줄에 하나씩 "- 항목: 내용" 형식으로 쓴다.
              무엇, 대상, 일시, 장소, 해야 할 일, 마감일, 준비물, 신청 방법, 문의
            - contentVi: contentKo와 같은 내용을 쉬운 베트남어로 쓴다.
              항목 이름은 반드시 아래 표현을 그대로 쓴다.
              무엇=Nội dung, 대상=Đối tượng, 일시=Thời gian, 장소=Địa điểm,
              해야 할 일=Việc cần làm, 마감일=Hạn chót, 준비물=Chuẩn bị,
              신청 방법=Cách đăng ký, 문의=Liên hệ
            - 원문에 없는 항목은 줄을 쓰지 않는다.
            - 마크다운 기호(**, #)는 쓰지 않는다.
            """;

    private static final LocalTime DUE_TIME = LocalTime.of(23, 59);
    private static final int MAX_ERROR_LENGTH = 500;
    private static final int MAX_TITLE_LENGTH = 255;

    private final GeminiClient geminiClient;
    private final AiMapper aiMapper;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate transactionTemplate;
    private final AlarmNotifyService alarmNotifyService;

    // ===== 할 일·마감일 추출 =====

    @Override
    public LetterAnalysis analyze(String maskedText, LocalDate publishedDate) {
        String userPrompt = "게시일: " + publishedDate + "\n\n" + maskedText;
        LetterExtraction extraction = geminiClient.ask(EXTRACTION_PROMPT, userPrompt, LetterExtraction.class);

        if (extraction == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "AI 응답을 읽지 못했습니다.");
        }
        return toAnalysis(extraction);
    }

    @Override
    public LetterAnalysis analyzeAndSave(Long noticeId, String maskedText, LocalDate publishedDate) {
        validateNotice(noticeId);
        LetterAnalysis analysis = callOrRecordFailure(noticeId, () -> analyze(maskedText, publishedDate));

        transactionTemplate.executeWithoutResult(status -> {
            aiMapper.updateNoticeAnalysis(
                    noticeId,
                    analysis.category().name(),
                    analysis.dueDate() == null ? null : analysis.dueDate().atTime(DUE_TIME),
                    analysis.replyRequired());
            aiMapper.saveAnalysis(
                    noticeId,
                    jsonMapper.writeValueAsString(analysis),
                    AiProcessingStatus.ANALYZED.name());
        });
        return analysis;
    }

    /** 잘못된 날짜와 목록 밖의 카테고리는 저장되지 않게 바꾼다. 테스트에서 직접 부르려고 public으로 둔다. */
    public LetterAnalysis toAnalysis(LetterExtraction extraction) {
        return new LetterAnalysis(
                LetterCategory.fromLabel(extraction.category()),
                parseDate(extraction.dueDate()),
                Boolean.TRUE.equals(extraction.replyRequired()),
                orEmpty(extraction.tasks()),
                matchSize(extraction.tasksVi(), extraction.tasks()),
                orEmpty(extraction.supplies()),
                matchSize(extraction.suppliesVi(), extraction.supplies()),
                extraction.applicationMethod(),
                extraction.applicationMethodVi()
        );
    }

    // ===== 한 줄 요약·정리문 =====

    @Override
    public LetterSummary summarize(String title, String maskedText) {
        String userPrompt = "제목: " + title + "\n\n" + maskedText;
        LetterSummary summary = geminiClient.ask(SUMMARY_PROMPT, userPrompt, LetterSummary.class);
        return validateSummary(summary);
    }

    @Override
    public LetterSummary summarizeAndSave(Long noticeId, String title, String maskedText) {
        validateNotice(noticeId);
        LetterSummary summary = callOrRecordFailure(noticeId, () -> summarize(title, maskedText));

        aiMapper.saveSummary(
                noticeId,
                summary.titleVi(),
                summary.summaryKo(),
                summary.summaryVi(),
                summary.contentKo(),
                summary.contentVi(),
                AiProcessingStatus.COMPLETED.name());
        // 정리가 끝난 통신문을 팔로워에게 알림 (실패해도 정리 결과에는 영향 없음)
        alarmNotifyService.notifyNewNotice(noticeId);
        return summary;
    }

    /** 비어 있는 결과는 저장하지 않고, 요약은 첫 줄만 남긴다. 테스트에서 직접 부르려고 public으로 둔다. */
    public LetterSummary validateSummary(LetterSummary summary) {
        if (summary == null
                || isBlank(summary.summaryKo()) || isBlank(summary.summaryVi())
                || isBlank(summary.contentKo()) || isBlank(summary.contentVi())) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "AI 요약 결과가 비어 있습니다.");
        }
        return new LetterSummary(
                toTitle(summary.titleVi()),
                firstLine(summary.summaryVi()),
                summary.contentVi().strip(),
                firstLine(summary.summaryKo()),
                summary.contentKo().strip());
    }

    // ===== 공통 =====

    private void validateNotice(Long noticeId) {
        if (!aiMapper.existsNotice(noticeId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "가정통신문을 찾을 수 없습니다.");
        }
    }

    /** AI 호출이 실패하면 실패 상태와 사유를 남기고 예외를 다시 던진다. */
    private <T> T callOrRecordFailure(Long noticeId, Supplier<T> aiCall) {
        try {
            return aiCall.get();
        } catch (RuntimeException e) {
            log.error("가정통신문 AI 처리 실패. noticeId={}", noticeId, e);
            aiMapper.saveFailure(noticeId, shorten(e.getMessage()));
            throw e;
        }
    }

    private LocalDate parseDate(String value) {
        if (isBlank(value) || "null".equalsIgnoreCase(value)) {
            return null;
        }
        try {
            return LocalDate.parse(value); // 2026-02-30 같은 없는 날짜는 예외가 난다.
        } catch (DateTimeParseException e) {
            log.warn("AI가 잘못된 마감일을 반환했습니다: {}", value);
            return null;
        }
    }

    private List<String> orEmpty(List<String> values) {
        return values == null ? List.of() : values;
    }

    /** 번역한 목록의 개수가 원래 목록과 다르면 짝이 어긋나므로 쓰지 않는다. */
    private List<String> matchSize(List<String> translated, List<String> original) {
        return orEmpty(translated).size() == orEmpty(original).size() ? orEmpty(translated) : List.of();
    }

    /** 제목 번역이 없으면 null로 두고 화면에서 한국어 제목을 쓴다. */
    private String toTitle(String value) {
        if (isBlank(value)) {
            return null;
        }
        String title = firstLine(value);
        return title.length() > MAX_TITLE_LENGTH ? title.substring(0, MAX_TITLE_LENGTH) : title;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String firstLine(String value) {
        return value.strip().lines().findFirst().orElse("");
    }

    private String shorten(String message) {
        if (isBlank(message)) {
            return "알 수 없는 오류";
        }
        return message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message;
    }
}