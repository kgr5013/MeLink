package backend.spring.melinkbackend.ai.mapper;

import backend.spring.melinkbackend.ai.dto.LetterDetailRow;
import backend.spring.melinkbackend.ai.dto.LetterListResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LetterMapper {
    List<LetterListResponse> findLetters(@Param("memberId") Long memberId,
                                         @Param("premium") boolean premium,
                                         @Param("category") String category,
                                         @Param("sort") String sort,
                                         @Param("limit") int limit,
                                         @Param("offset") int offset);

    LetterDetailRow findLetter(@Param("memberId") Long memberId, @Param("noticeId") Long noticeId);

    int retryLetter(@Param("noticeId") Long noticeId);
}
