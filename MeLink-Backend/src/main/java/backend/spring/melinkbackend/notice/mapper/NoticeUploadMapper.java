package backend.spring.melinkbackend.notice.mapper;

import backend.spring.melinkbackend.notice.domain.Notices;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NoticeUploadMapper {

    void saveUploadedNotice(Notices notice);

    String findProcessingStatus(@Param("noticeId") Long noticeId);

    boolean existsMyUpload(@Param("memberId") Long memberId, @Param("noticeId") Long noticeId,
                           @Param("sourceType") String sourceType);

    String findMyUploadStatusForUpdate(@Param("memberId") Long memberId, @Param("noticeId") Long noticeId,
                                       @Param("sourceType") String sourceType);

    void detachCalendarEvents(@Param("noticeId") Long noticeId);

    void deleteTasks(@Param("noticeId") Long noticeId);

    void deleteAiResult(@Param("noticeId") Long noticeId);

    void deleteNotice(@Param("noticeId") Long noticeId);
}
