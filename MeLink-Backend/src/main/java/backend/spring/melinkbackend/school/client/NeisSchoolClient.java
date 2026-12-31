package backend.spring.melinkbackend.school.client;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.school.domain.School;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// 나이스 교육정보 개방 포털 학교기본정보(schoolInfo) API 클라이언트
// 키는 application-secret.properties의 neis.api-key에 둔다 (Git 업로드 금지).
@Slf4j
@Component
public class NeisSchoolClient {

    private static final String BASE_URL = "https://open.neis.go.kr/hub";
    private static final String GYEONGGI_OFFICE_CODE = "J10";
    private static final String ELEMENTARY_SCHOOL = "초등학교";
    private static final String SUPPORTED_CITY = "화성시";
    private static final String SUPPORTED_REGION_CODE = "HWASEONG";
    private static final String NO_DATA_CODE = "INFO-200";
    private static final int PAGE_SIZE = 1000;
    private static final int MAX_PAGE_COUNT = 10;

    private final RestClient restClient;
    private final String apiKey;

    public NeisSchoolClient(@Value("${neis.api-key:}") String apiKey) {
        this.restClient = RestClient.builder().baseUrl(BASE_URL).build();
        this.apiKey = apiKey;
    }

    // 경기도교육청 초등학교 중 도로명주소에 '화성시'가 들어간 학교만 돌려준다.
    public List<School> fetchSupportedSchools() {
        List<School> schools = new ArrayList<>();
        for (int pageIndex = 1; pageIndex <= MAX_PAGE_COUNT; pageIndex++) {
            List<Map<String, Object>> rows = fetchPage(pageIndex);
            for (Map<String, Object> row : rows) {
                String address = text(row, "ORG_RDNMA");
                if (address != null && address.contains(SUPPORTED_CITY)) {
                    schools.add(School.fromNeis(
                            text(row, "SD_SCHUL_CODE"),
                            text(row, "ATPT_OFCDC_SC_CODE"),
                            text(row, "SCHUL_NM"),
                            text(row, "SCHUL_KND_SC_NM"),
                            address,
                            SUPPORTED_REGION_CODE));
                }
            }
            if (rows.size() < PAGE_SIZE) {
                break;
            }
        }
        return schools;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> fetchPage(int pageIndex) {
        Map<String, Object> body;
        try {
            body = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/schoolInfo")
                            .queryParam("KEY", apiKey)
                            .queryParam("Type", "json")
                            .queryParam("pIndex", pageIndex)
                            .queryParam("pSize", PAGE_SIZE)
                            .queryParam("ATPT_OFCDC_SC_CODE", GYEONGGI_OFFICE_CODE)
                            .queryParam("SCHUL_KND_SC_NM", ELEMENTARY_SCHOOL)
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
        } catch (RestClientException e) {
            // 예외 메시지에는 인증키가 든 주소가 섞일 수 있어 종류만 남긴다.
            log.error("나이스 학교 정보 요청 실패. page={}, 원인={}", pageIndex, e.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "나이스 학교 정보 요청에 실패했습니다.");
        }
        if (body == null) {
            return List.of();
        }
        // 데이터가 없으면 {"RESULT": {"CODE": "INFO-200", ...}} 형태로 온다.
        Object result = body.get("RESULT");
        if (result instanceof Map<?, ?> resultMap && NO_DATA_CODE.equals(resultMap.get("CODE"))) {
            return List.of();
        }
        // 정상 응답: {"schoolInfo": [ {"head": [...]}, {"row": [...]} ]}
        Object schoolInfo = body.get("schoolInfo");
        if (!(schoolInfo instanceof List<?> sections)) {
            log.error("나이스 학교 정보 응답 형식 오류. page={}, code={}", pageIndex,
                    result instanceof Map<?, ?> resultMap ? resultMap.get("CODE") : null);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "나이스 응답 형식이 올바르지 않습니다.");
        }
        for (Object section : sections) {
            if (section instanceof Map<?, ?> sectionMap && sectionMap.get("row") instanceof List<?> rows) {
                return (List<Map<String, Object>>) rows;
            }
        }
        return List.of();
    }

    private String text(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? null : value.toString().trim();
    }
}