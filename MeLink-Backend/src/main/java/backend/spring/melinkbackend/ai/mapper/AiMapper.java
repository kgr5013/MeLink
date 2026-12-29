package backend.spring.melinkbackend.ai.mapper;

import backend.spring.melinkbackend.ai.domain.AiResult;
import java.time.LocalDateTime;
import java.util.List;

import backend.spring.melinkbackend.ai.dto.PendingNotice;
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

    // 요약·정리문 저장. 할 일 추출 결과가 있는 행에 이어서 채운다.
    void saveSummary(@Param("noticeId") Long noticeId,
                     @Param("titleVi") String titleVi,
                     @Param("summaryKo") String summaryKo,
                     @Param("summaryVi") String summaryVi,
                     @Param("contentKo") String contentKo,
                     @Param("contentVi") String contentVi,
                     @Param("processingStatus") String processingStatus);

    List<PendingNotice> findPendingNotices(@Param("limit") int limit);

    // 실패한 건을 다시 대기 상태로 돌린다. 한 건당 maxRetry번까지만
    int requeueFailedNotices(@Param("maxRetry") int maxRetry);

    // 처리 중에 서버가 꺼져 멈춘 건을 다시 대기 상태로 돌린다
    int resetProcessingNotices();

    int markProcessing(@Param("noticeId") Long noticeId);

    void updateNoticeStatus(@Param("noticeId") Long noticeId,
                            @Param("processingStatus") String processingStatus);

    AiResult findAiResultByNoticeId(@Param("noticeId") Long noticeId);
}