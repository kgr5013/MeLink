package backend.spring.melinkbackend.report.mapper;

import backend.spring.melinkbackend.report.domain.Report;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReportMapper {

    // 신고할 수 있는 대상의 작성자 ID. 없거나 삭제됐거나 내가 볼 수 없으면 null, 작성자가 없는 대상(정리문·메뉴)은 0
    Long findTargetWriterId(@Param("targetType") String targetType,
                            @Param("targetId") Long targetId,
                            @Param("memberId") Long memberId);

    void saveReport(Report report);
}