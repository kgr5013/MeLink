package backend.spring.melinkbackend.admin.mapper;

import backend.spring.melinkbackend.admin.dto.AdminMemberDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AdminMemberMapper {
    List<String> relatedTables();
    List<AdminMemberDto> search(String keyword, boolean suspended, int offset, int size, boolean subscriptions);
    long count(String keyword, boolean suspended);
    AdminMemberDto find(long memberId, boolean subscriptions);
    List<String> followedSchools(long memberId);
    List<String> childSchools(long memberId);
    String currentReason(long memberId);
    String lockStatus(long memberId);
    void changeStatus(long memberId, String status);
    void suspend(long memberId, long adminId, String reason);
    void release(long memberId, long adminId);
}
