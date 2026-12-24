package backend.spring.melinkbackend.ai.mapper;

import backend.spring.melinkbackend.ai.dto.TaskTitle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AiTaskMapper {
    List<Long> findTargetMemberIds(@Param("noticeId") Long noticeId);

    int insertTasks(@Param("memberId") Long memberId,
                    @Param("noticeId") Long noticeId,
                    @Param("category") String category,
                    @Param("dueDate") LocalDateTime dueDate,
                    @Param("replyRequired") boolean replyRequired,
                    @Param("titles") List<TaskTitle> titles);
}
