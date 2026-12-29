package backend.spring.melinkbackend.ai.dto;

import java.util.List;

public record LetterExtraction(
        String category,
        String dueDate,
        Boolean replyRequired,
        List<String> tasks,
        List<String> tasksVi,
        List<String> supplies,
        List<String> suppliesVi,
        String applicationMethod,
        String applicationMethodVi
) {
}