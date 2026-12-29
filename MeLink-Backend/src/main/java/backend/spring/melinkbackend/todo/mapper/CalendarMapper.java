package backend.spring.melinkbackend.todo.mapper;

import backend.spring.melinkbackend.todo.domain.CalendarIntegration;
import backend.spring.melinkbackend.todo.dto.CalendarDeletedRow;
import backend.spring.melinkbackend.todo.dto.CalendarTodoRow;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

// calendar_integrations, calendar_events 테이블
@Mapper
public interface CalendarMapper {

    // ===== 연결 정보 =====

    CalendarIntegration findIntegration(@Param("memberId") Long memberId);

    int insertIntegration(@Param("memberId") Long memberId,
                          @Param("email") String email,
                          @Param("accessToken") String accessToken,
                          @Param("refreshToken") String refreshToken,
                          @Param("tokenExpiresAt") LocalDateTime tokenExpiresAt);

    int updateIntegration(@Param("memberId") Long memberId,
                          @Param("email") String email,
                          @Param("accessToken") String accessToken,
                          @Param("refreshToken") String refreshToken,
                          @Param("tokenExpiresAt") LocalDateTime tokenExpiresAt);

    int updateAccessToken(@Param("memberId") Long memberId,
                          @Param("accessToken") String accessToken,
                          @Param("tokenExpiresAt") LocalDateTime tokenExpiresAt);

    int disableSync(@Param("memberId") Long memberId);

    // 연결되어 있고 유료인 회원
    List<Long> findSyncMemberIds();

    // ===== 일정 =====

    List<CalendarTodoRow> findTodoRows(@Param("memberId") Long memberId);

    List<CalendarDeletedRow> findDeletedRows(@Param("memberId") Long memberId);

    int insertEvent(@Param("memberId") Long memberId,
                    @Param("integrationId") Long integrationId,
                    @Param("taskId") Long taskId,
                    @Param("title") String title,
                    @Param("description") String description,
                    @Param("date") LocalDate date,
                    @Param("googleEventId") String googleEventId,
                    @Param("syncStatus") String syncStatus);

    int updateEvent(@Param("eventId") Long eventId,
                    @Param("title") String title,
                    @Param("description") String description,
                    @Param("date") LocalDate date,
                    @Param("googleEventId") String googleEventId,
                    @Param("syncStatus") String syncStatus);

    int updateSyncStatus(@Param("eventId") Long eventId, @Param("syncStatus") String syncStatus);

    // 할 일을 지우기 직전에 호출. 일정 줄은 남겨 두어야 구글에서도 지울 수 있다.
    int detachTodo(@Param("memberId") Long memberId, @Param("taskId") Long taskId);

    int deleteEvent(@Param("eventId") Long eventId);

    int deleteAllEvents(@Param("memberId") Long memberId);

    int countEvents(@Param("memberId") Long memberId, @Param("syncStatus") String syncStatus);
}
