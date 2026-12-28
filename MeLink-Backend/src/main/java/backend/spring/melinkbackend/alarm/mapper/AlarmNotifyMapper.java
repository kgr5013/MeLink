package backend.spring.melinkbackend.alarm.mapper;

import backend.spring.melinkbackend.alarm.dto.AlarmNoticeInfo;
import backend.spring.melinkbackend.alarm.dto.AlarmRecipient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AlarmNotifyMapper {

    AlarmRecipient findRecipient(@Param("memberId") Long memberId);

    List<AlarmRecipient> findSchoolFollowers(@Param("schoolId") Long schoolId);

    AlarmNoticeInfo findNoticeInfo(@Param("noticeId") Long noticeId);

    Long findPostWriterId(@Param("postId") Long postId);

    Long findCommentWriterId(@Param("commentId") Long commentId);

    String findNickname(@Param("memberId") Long memberId);
}