package backend.spring.melinkbackend.notice.mapper;

import backend.spring.melinkbackend.notice.domain.Schools;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface GetMapper {

    List<Schools> findAllSchools();

}
