package backend.spring.melinkbackend.alarm.mapper;

import backend.spring.melinkbackend.alarm.dto.AlarmChildAllergy;
import backend.spring.melinkbackend.alarm.dto.AlarmDeadlineNotice;
import backend.spring.melinkbackend.alarm.dto.AlarmDeadlineTask;
import backend.spring.melinkbackend.alarm.dto.AlarmMealMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AlarmScheduleMapper {

    // premiumOnly가 true면 유료 구독 중인 회원의 할 일만 조회
    List<AlarmDeadlineTask> findDeadlineTasks(@Param("from") LocalDateTime from,
                                              @Param("to") LocalDateTime to,
                                              @Param("premiumOnly") boolean premiumOnly);

    // 무료 회원에게 알릴, 마감일이 [from, to) 사이인 가정통신문
    List<AlarmDeadlineNotice> findFreeDeadlineNotices(@Param("from") LocalDateTime from,
                                                      @Param("to") LocalDateTime to);

    List<AlarmChildAllergy> findChildAllergies();

    List<AlarmMealMenu> findMealMenus(@Param("schoolId") Long schoolId,
                                      @Param("mealDate") LocalDate mealDate);

    boolean existsAlarmSince(@Param("memberId") Long memberId,
                             @Param("type") String type,
                             @Param("relatedType") String relatedType,
                             @Param("relatedId") Long relatedId,
                             @Param("since") LocalDateTime since);
}