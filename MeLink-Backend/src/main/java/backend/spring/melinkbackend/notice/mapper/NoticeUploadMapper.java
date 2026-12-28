package backend.spring.melinkbackend.notice.mapper;

import backend.spring.melinkbackend.notice.domain.Notices;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NoticeUploadMapper {

    void saveUploadedNotice(Notices notice);

    String findProcessingStatus(@Param("noticeId") Long noticeId);
}
