package backend.spring.melinkbackend.alarm.mapper;

import backend.spring.melinkbackend.alarm.dto.AlarmChildAllergy;
import backend.spring.melinkbackend.alarm.dto.AlarmDeadlineTask;
import backend.spring.melinkbackend.alarm.dto.AlarmMealMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AlarmScheduleMapper {

    List<AlarmDeadlineTask> findDeadlineTasks(@Param("from") LocalDateTime from,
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