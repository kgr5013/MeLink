package backend.spring.melinkbackend.school.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.school.client.NeisSchoolClient;
import backend.spring.melinkbackend.school.dto.SchoolResponse;
import backend.spring.melinkbackend.school.domain.School;
import backend.spring.melinkbackend.school.mapper.SchoolMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 학교 검색·상세·나이스 동기화 (FUNC-SCHOOL-001 ~ 004, REQ-SCH-001)
@Slf4j
@Service
@RequiredArgsConstructor
public class SchoolService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int UPSERT_BATCH_SIZE = 200;

    private final SchoolMapper schoolMapper;
    private final NeisSchoolClient neisSchoolClient;

    // DB에는 지원 지역(화성시) 초등학교만 들어 있으므로 결과도 지원 지역으로 한정된다.
    // memberId는 비회원이면 null.
    @Transactional(readOnly = true)
    public List<SchoolResponse> searchSchools(String keyword, Long memberId, int page, Integer size) {
        int pageSize = (size == null || size <= 0) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        int offset = Math.max(page, 0) * pageSize;
        String trimmedKeyword = keyword == null ? null : keyword.trim();
        return schoolMapper.searchSchools(trimmedKeyword, memberId, pageSize, offset);
    }

    @Transactional(readOnly = true)
    public SchoolResponse findSchool(Long schoolId, Long memberId) {
        SchoolResponse school = schoolMapper.findSchoolById(schoolId, memberId);
        if (school == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "존재하지 않는 학교입니다.");
        }
        return school;
    }

    // 나이스 학교기본정보로 화성시 초등학교 목록을 불러와 저장한다. 반환값은 받은 학교 수.
    @Transactional
    public int syncSchools() {
        List<School> rows = neisSchoolClient.fetchSupportedSchools();
        for (int from = 0; from < rows.size(); from += UPSERT_BATCH_SIZE) {
            int to = Math.min(from + UPSERT_BATCH_SIZE, rows.size());
            schoolMapper.upsertSchools(rows.subList(from, to));
        }
        log.info("학교 정보 동기화 완료. {}곳", rows.size());
        return rows.size();
    }
}