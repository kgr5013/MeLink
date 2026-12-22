package backend.spring.melinkbackend.ai.service;

import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.mapper.AiTaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiTaskServiceImpl implements AiTaskService {
    private final AiTaskMapper aiTaskMapper;

    @Override
    @Transactional
    public int createTasks(Long noticeId, LetterAnalysis analysis) {
        if (analysis.tasks().isEmpty())
            return 0;
        LocalDateTime dueDate = analysis.dueDate() == null ? null : analysis.dueDate().atTime(23, 59);

        int count = 0;
        for (Long memberId : aiTaskMapper.findTargetMemberIds(noticeId)) {
            count += aiTaskMapper.insertTasks(memberId,
                    noticeId,
                    analysis.category().name(),
                    dueDate,
                    analysis.replyRequired(),
                    analysis.tasks());
        }

        return count;
    }
}
