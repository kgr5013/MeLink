package backend.spring.melinkbackend.todo.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.todo.dto.TodoCompleteRequest;
import backend.spring.melinkbackend.todo.dto.TodoResponse;
import backend.spring.melinkbackend.todo.dto.TodoUpdateRequest;
import backend.spring.melinkbackend.todo.service.TodoService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// 할 일 API (유료 회원 전용)
@RestController
@RequiredArgsConstructor
public class TodoController {

    private final TodoService todoService;

    @GetMapping("/api/tasks")
    public ApiResponse<List<TodoResponse>> findAllTodos(
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("할 일 조회 성공", todoService.findAllTodos(memberId));
    }

    @PatchMapping("/api/tasks/{taskId}")
    public ApiResponse<Void> updateTodo(
            @PathVariable Long taskId,
            @Valid @RequestBody TodoUpdateRequest request,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        todoService.updateTodo(memberId, taskId, request);
        return ApiResponse.success("할 일을 수정했습니다.", null);
    }

    @PatchMapping("/api/tasks/{taskId}/completed")
    public ApiResponse<Void> updateCompleted(
            @PathVariable Long taskId,
            @Valid @RequestBody TodoCompleteRequest request,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        todoService.updateCompleted(memberId, taskId, request.completed());
        return ApiResponse.success("완료 상태를 바꿨습니다.", null);
    }

    @DeleteMapping("/api/tasks/{taskId}")
    public ApiResponse<Void> deleteTodo(
            @PathVariable Long taskId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        todoService.deleteTodo(memberId, taskId);
        return ApiResponse.success("할 일을 삭제했습니다.", null);
    }
}
