package backend.spring.melinkbackend.alarm.mapper;

import backend.spring.melinkbackend.alarm.domain.Alarm;
import backend.spring.melinkbackend.alarm.dto.AlarmEmailTarget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AlarmMapper {

    int insertAlarm(Alarm alarm);

    List<Alarm> findAlarms(@Param("memberId") Long memberId,
                           @Param("type") String type,
                           @Param("limit") int limit,
                           @Param("offset") int offset);

    List<Alarm> findUnreadAlarmsByType(@Param("memberId") Long memberId,
                                       @Param("type") String type,
                                       @Param("limit") int limit);

    int countUnread(@Param("memberId") Long memberId);

    int updateRead(@Param("memberId") Long memberId,
                   @Param("notificationId") Long notificationId);

    int updateAllRead(@Param("memberId") Long memberId);

    int deleteAlarm(@Param("memberId") Long memberId,
                    @Param("notificationId") Long notificationId);

    int deleteAllAlarms(@Param("memberId") Long memberId);

    AlarmEmailTarget findEmailTarget(@Param("memberId") Long memberId);

    Boolean findEmailEnabled(@Param("memberId") Long memberId);

    int updateEmailEnabled(@Param("memberId") Long memberId,
                           @Param("enabled") boolean enabled);

    int updateEmailSent(@Param("notificationId") Long notificationId);
}