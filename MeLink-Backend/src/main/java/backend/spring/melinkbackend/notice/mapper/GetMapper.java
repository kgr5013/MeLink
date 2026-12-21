package backend.spring.melinkbackend.notice.mapper;

import backend.spring.melinkbackend.notice.domain.Schools;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface GetMapper {

    List<Schools> findAllSchools();
    String findSourceUrl(@Param("school_id") Long school_id);

}
