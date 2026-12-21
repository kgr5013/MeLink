package backend.spring.melinkbackend.ai.dto;

import java.util.List;

public record LetterExtraction(
        String category,
        String dueDate,
        Boolean replyRequired,
        List<String> tasks,
        List<String> supplies,
        String applicationMethod
) {
}