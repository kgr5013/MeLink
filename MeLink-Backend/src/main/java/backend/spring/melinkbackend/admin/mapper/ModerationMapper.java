package backend.spring.melinkbackend.admin.mapper;

import backend.spring.melinkbackend.admin.dto.ModerationDto.*;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ModerationMapper {
    List<School> schools();
    List<Content> search(@Param("type") String type, @Param("keyword") String keyword,
                         @Param("schoolId") Long schoolId, @Param("offset") int offset);
    List<Report> reports(@Param("type") String type, @Param("status") String status, @Param("offset") int offset);
    Report report(@Param("id") long id, @Param("lock") boolean lock);
    Content original(@Param("type") String type, @Param("id") long id, @Param("lock") boolean lock);
    int hideMessage(@Param("id") long id);
    int resolve(@Param("id") long id, @Param("adminId") long adminId);
    void log(@Param("adminId") long adminId, @Param("type") String type, @Param("id") long id,
             @Param("reportId") Long reportId, @Param("action") String action);
}
