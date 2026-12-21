package backend.spring.melinkbackend.ai.mapper;

import backend.spring.melinkbackend.ai.domain.AiResult;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AiMapper {

    boolean existsNotice(@Param("noticeId") Long noticeId);

    int updateNoticeAnalysis(@Param("noticeId") Long noticeId,
                             @Param("category") String category,
                             @Param("dueDate") LocalDateTime dueDate,
                             @Param("replyRequired") boolean replyRequired);

    void saveAnalysis(@Param("noticeId") Long noticeId,
                      @Param("analysisData") String analysisData,
                      @Param("processingStatus") String processingStatus);

    void saveFailure(@Param("noticeId") Long noticeId,
                     @Param("errorMessage") String errorMessage);

    AiResult findAiResultByNoticeId(@Param("noticeId") Long noticeId);
}