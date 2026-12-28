package backend.spring.melinkbackend.member.mapper;

import backend.spring.melinkbackend.member.dto.ProfileDto.*;
import backend.spring.melinkbackend.member.entity.Member;
import java.util.List;
import java.util.Set;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProfileMapper {
    Account account(long id);
    Member lock(long id);
    boolean duplicate(@Param("id") long id, @Param("nickname") String nickname);
    void update(@Param("id") long id, @Param("nickname") String nickname, @Param("enabled") boolean enabled);
    Set<String> columns();
    List<School> schools(long id);
    Plan plan(@Param("id") long id, @Param("billing") boolean billing);
    void cancel(@Param("id") long id, @Param("columns") Set<String> columns);
    void disableBilling(long id);
    void deleteVerifications(String email);
    void deleteConsents(long id);
    void deleteFollows(long id);
    void deleteAllergies(long id);
    void deleteChildren(long id);
    void deleteCalendarEvents(long id);
    void deleteCalendarIntegration(long id);
    void deleteTasks(long id);
    void deleteNotifications(long id);
    int anonymize(@Param("id") long id, @Param("alias") String alias);
}
