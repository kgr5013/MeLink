package backend.spring.melinkbackend.ai.service;

import backend.spring.melinkbackend.ai.client.GeminiClient;
import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.LetterCategory;
import backend.spring.melinkbackend.ai.dto.LetterExtraction;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import backend.spring.melinkbackend.ai.domain.AiProcessingStatus;
import backend.spring.melinkbackend.ai.mapper.AiMapper;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiLetterService {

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
            - supplies: 준비물. 없으면 빈 목록.
            - applicationMethod: 신청·제출 방법을 한 문장으로 쓴다. 없으면 null.
            """;

    private final GeminiClient geminiClient;
    private static final LocalTime DUE_TIME = LocalTime.of(23, 59);
    private static final int MAX_ERROR_LENGTH = 500;

    private final AiMapper aiMapper;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate transactionTemplate;


    public LetterAnalysis analyze(String maskedText, LocalDate publishedDate) {
        String userPrompt = "게시일: " + publishedDate + "\n\n" + maskedText;
        LetterExtraction extraction = geminiClient.ask(EXTRACTION_PROMPT, userPrompt, LetterExtraction.class);

        if (extraction == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "AI 응답을 읽지 못했습니다.");
        }
        return toAnalysis(extraction);
    }

    public LetterAnalysis toAnalysis(LetterExtraction extraction) {
        return new LetterAnalysis(
                LetterCategory.fromLabel(extraction.category()),
                parseDate(extraction.dueDate()),
                Boolean.TRUE.equals(extraction.replyRequired()),
                orEmpty(extraction.tasks()),
                orEmpty(extraction.supplies()),
                extraction.applicationMethod()
        );
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank() || "null".equalsIgnoreCase(value)) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            log.warn("AI가 잘못된 마감일을 반환했습니다: {}", value);
            return null;
        }
    }

    private List<String> orEmpty(List<String> values) {
        return values == null ? List.of() : values;
    }

    public LetterAnalysis analyzeAndSave(Long noticeId, String maskedText, LocalDate publishedDate) {
        if (!aiMapper.existsNotice(noticeId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "가정통신문을 찾을 수 없습니다.");
        }

        LetterAnalysis analysis = analyzeOrRecordFailure(noticeId, maskedText, publishedDate);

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

    private LetterAnalysis analyzeOrRecordFailure(Long noticeId, String maskedText, LocalDate publishedDate) {
        try {
            return analyze(maskedText, publishedDate);
        } catch (RuntimeException e) {
            log.error("가정통신문 AI 추출 실패. noticeId={}", noticeId, e);
            aiMapper.saveFailure(noticeId, shorten(e.getMessage()));
            throw e;
        }
    }

    private String shorten(String message) {
        if (message == null || message.isBlank()) {
            return "알 수 없는 오류";
        }
        return message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message;
    }
}