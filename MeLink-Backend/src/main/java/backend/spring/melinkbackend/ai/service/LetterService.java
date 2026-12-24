package backend.spring.melinkbackend.ai.service;

import backend.spring.melinkbackend.ai.dto.LetterCategory;
import backend.spring.melinkbackend.ai.dto.LetterCompareResponse;
import backend.spring.melinkbackend.ai.dto.LetterDetailResponse;
import backend.spring.melinkbackend.ai.dto.LetterListResponse;
import backend.spring.melinkbackend.ai.dto.LetterSort;

import java.util.List;

public interface LetterService {
    List<LetterListResponse> findLetters(Long memberId, LetterCategory category, LetterSort sort, int page);

    LetterDetailResponse findLetter(Long memberId, Long noticeId);

    LetterCompareResponse compareLetter(Long memberId, Long noticeId);

    void retryLetter(Long memberId, Long noticeId);
}
