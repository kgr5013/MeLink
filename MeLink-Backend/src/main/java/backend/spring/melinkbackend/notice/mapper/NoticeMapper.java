package backend.spring.melinkbackend.notice.mapper;

import backend.spring.melinkbackend.notice.domain.Schools;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NoticeMapper {

    List<Schools> findAllSchools();

    String findSourceUrl(@Param("school_id") Long school_id);

    //not null 부분 해결해야 됨.
    void postNotice(@Param("source_url") String source_url, @Param("school_id") Long school_id);
}