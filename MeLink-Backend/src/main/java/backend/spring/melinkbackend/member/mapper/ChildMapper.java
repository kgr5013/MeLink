package backend.spring.melinkbackend.member.mapper;

import backend.spring.melinkbackend.member.dto.ChildRequest;
import backend.spring.melinkbackend.member.dto.ChildResponse;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ChildMapper {
    Long lockMember(@Param("memberId") long memberId);
    List<ChildResponse> findAll(@Param("memberId") long memberId);
    boolean supported(@Param("schoolId") long schoolId);
    void insert(@Param("memberId") long memberId, @Param("child") ChildRequest child);
    void update(@Param("memberId") long memberId, @Param("childId") long childId,
                @Param("child") ChildRequest child);
}
