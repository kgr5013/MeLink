package backend.spring.melinkbackend.ai.dto;

import java.time.LocalDate;
import java.util.List;

public record LetterAnalysis(
        LetterCategory category,
        LocalDate dueDate,
        boolean replyRequired,
        List<String> tasks,
        List<String> supplies,
        String applicationMethod
) {
}