package backend.spring.melinkbackend.notice.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PostMapper {

    //not null 부분 해결해야 됨.
    void postNotice(@Param("source_url") String source_url, @Param("school_id") Long school_id );

}
