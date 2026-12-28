package backend.spring.melinkbackend.member.mapper;

import backend.spring.melinkbackend.member.dto.AllergyDto.Item;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AllergyMapper {
    record State(long childId, String ciphertext, Boolean agreed) {}
    List<Item> items();
    State state(@Param("memberId") long memberId, @Param("childId") long childId);
    void insertConsent(@Param("memberId") long memberId, @Param("childId") long childId);
    void changeConsent(@Param("memberId") long memberId, @Param("childId") long childId, @Param("agreed") boolean agreed);
    void save(@Param("memberId") long memberId, @Param("childId") long childId, @Param("value") String value);
}
