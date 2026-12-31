package backend.spring.melinkbackend.todo.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.todo.dto.TodoResponse;
import backend.spring.melinkbackend.todo.dto.TodoUpdateRequest;
import backend.spring.melinkbackend.todo.mapper.CalendarMapper;
import backend.spring.melinkbackend.todo.mapper.TodoMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 할 일 체크리스트 (FUNC-TODO-001 ~ 007, REQ-TOD-001 ~ 003). 유료 회원 전용, 본인 할 일만 다룬다.
@Slf4j
@Service
@RequiredArgsConstructor
public class TodoService {

    private final TodoMapper todoMapper;
    private final CalendarMapper calendarMapper;

    @Transactional(readOnly = true)
    public List<TodoResponse> findAllTodos(Long memberId) {
        validatePremium(memberId);
        return todoMapper.findAllTodos(memberId);
    }

    @Transactional
    public void updateTodo(Long memberId, Long taskId, TodoUpdateRequest request) {
        validatePremium(memberId);
        validateFound(todoMapper.updateTodo(memberId, taskId, request.taskTitle().trim(), request.dueDate()));
        log.info("할 일 수정. memberId={}, taskId={}", memberId, taskId);
    }

    // 완료한 할 일은 is_completed = TRUE라서 피드의 마감 임박 목록에서도 빠진다.
    @Transactional
    public void updateCompleted(Long memberId, Long taskId, boolean completed) {
        validatePremium(memberId);
        validateFound(todoMapper.updateCompleted(memberId, taskId, completed));
        log.info("할 일 완료 상태 변경. memberId={}, taskId={}, completed={}", memberId, taskId, completed);
    }

    @Transactional
    public void deleteTodo(Long memberId, Long taskId) {
        validatePremium(memberId);
        // 구글 캘린더에 등록한 일정도 다음 동기화 때 지워지게 표시한다.
        calendarMapper.detachTodo(memberId, taskId);
        validateFound(todoMapper.deleteTodo(memberId, taskId));
        log.info("할 일 삭제. memberId={}, taskId={}", memberId, taskId);
    }

    private void validatePremium(Long memberId) {
        if (!todoMapper.isPremiumMember(memberId)) {
            throw new BusinessException(ErrorCode.PAID_ONLY, "할 일 체크리스트는 유료 회원만 이용할 수 있습니다.");
        }
    }

    // 남의 할 일도 "없음"으로 알려서 존재 여부를 드러내지 않는다.
    private void validateFound(int changedCount) {
        if (changedCount == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "이미 삭제했거나 없는 할 일입니다.");
        }
    }
}
