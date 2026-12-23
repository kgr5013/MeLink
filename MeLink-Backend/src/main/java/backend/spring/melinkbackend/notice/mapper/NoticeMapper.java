package backend.spring.melinkbackend.notice.mapper;

import backend.spring.melinkbackend.notice.domain.Notices;
import backend.spring.melinkbackend.notice.domain.Schools;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NoticeMapper {

    List<Schools> findFollowedSchools();

    boolean existsByExternalId(@Param("externalId") String externalId);

    void postNotice(Notices notice);
}
