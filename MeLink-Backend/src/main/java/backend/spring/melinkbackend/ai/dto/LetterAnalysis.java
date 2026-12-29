package backend.spring.melinkbackend.ai.dto;

import java.time.LocalDate;
import java.util.List;

public record LetterAnalysis(
        LetterCategory category,
        LocalDate dueDate,
        boolean replyRequired,
        List<String> tasks,
        List<String> tasksVi,      // tasks와 순서·개수가 같다. 맞지 않으면 빈 목록
        List<String> supplies,
        List<String> suppliesVi,   // supplies와 순서·개수가 같다. 맞지 않으면 빈 목록
        String applicationMethod,
        String applicationMethodVi
) {
}