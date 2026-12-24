package backend.spring.melinkbackend.ai.service;

import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.TaskTitle;
import backend.spring.melinkbackend.ai.mapper.AiTaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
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

        List<TaskTitle> titles = toTitles(analysis);

        int count = 0;
        for (Long memberId : aiTaskMapper.findTargetMemberIds(noticeId)) {
            count += aiTaskMapper.insertTasks(memberId,
                    noticeId,
                    analysis.category().name(),
                    dueDate,
                    analysis.replyRequired(),
                    titles);
        }

        return count;
    }

    // 한국어와 베트남어 할 일을 순서대로 짝짓는다.
    private List<TaskTitle> toTitles(LetterAnalysis analysis) {
        List<String> tasks = analysis.tasks();
        List<String> tasksVi = analysis.tasksVi();
        boolean paired = tasksVi != null && tasksVi.size() == tasks.size();

        List<TaskTitle> titles = new ArrayList<>();
        for (int i = 0; i < tasks.size(); i++) {
            titles.add(new TaskTitle(tasks.get(i), paired ? tasksVi.get(i) : null));
        }
        return titles;
    }
}
