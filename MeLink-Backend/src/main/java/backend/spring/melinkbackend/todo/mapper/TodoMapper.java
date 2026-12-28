package backend.spring.melinkbackend.todo.mapper;

import backend.spring.melinkbackend.todo.dto.TodoResponse;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

// tasks 테이블
@Mapper
public interface TodoMapper {

    List<TodoResponse> findAllTodos(@Param("memberId") Long memberId);

    int updateTodo(@Param("memberId") Long memberId,
                   @Param("taskId") Long taskId,
                   @Param("taskTitle") String taskTitle,
                   @Param("dueDate") LocalDate dueDate);

    int updateCompleted(@Param("memberId") Long memberId,
                        @Param("taskId") Long taskId,
                        @Param("completed") boolean completed);

    int deleteTodo(@Param("memberId") Long memberId, @Param("taskId") Long taskId);

    // TODO(결제 담당): payment 패키지 Service에 유료 회원 판별 메서드가 있으면 그쪽 호출로 바꾸고 이 쿼리는 삭제
    boolean isPremiumMember(@Param("memberId") Long memberId);
}
