package backend.spring.melinkbackend.ai.service;

import backend.spring.melinkbackend.ai.dto.LetterAnalysis;

public interface AiTaskService {
    int createTasks(Long noticeId, LetterAnalysis analysis);
}
