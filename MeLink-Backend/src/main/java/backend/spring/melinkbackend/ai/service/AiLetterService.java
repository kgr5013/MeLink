package backend.spring.melinkbackend.ai.service;

import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.LetterSummary;
import java.time.LocalDate;

// 가정통신문 AI 처리. 입력 텍스트는 반드시 개인정보를 가린 것이어야 한다.
public interface AiLetterService {

    /** 할 일·마감일·회신 여부·카테고리를 추출한다. (FUNC-LETTER-016~020) */
    LetterAnalysis analyze(String maskedText, LocalDate publishedDate);

    /** 추출 결과를 notices, notice_ai_results에 저장한다. 실패하면 실패 상태와 사유를 남긴다. */
    LetterAnalysis analyzeAndSave(Long noticeId, String maskedText, LocalDate publishedDate);

    /** 한국어·베트남어 한 줄 요약과 정리문을 만든다. (FUNC-LETTER-023~025) */
    LetterSummary summarize(String title, String maskedText);

    /** 요약·정리문을 notice_ai_results에 저장한다. 실패하면 실패 상태와 사유를 남긴다. */
    LetterSummary summarizeAndSave(Long noticeId, String title, String maskedText);
}
