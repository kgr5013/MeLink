package backend.spring.melinkbackend.meal.client;

import backend.spring.melinkbackend.meal.dto.NeisMealResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class NeisMealClient {
    private static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String NO_DATA = "INFO-200";

    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final String apiKey;

    // 주소는 application.properties, 키는 secret 파일에서 읽음
    public NeisMealClient(JsonMapper jsonMapper,
                          @Value("${neis.api.base-url}") String baseUrl,
                          @Value("${neis.api-key}") String apiKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.jsonMapper = jsonMapper;
        this.apiKey = apiKey;
    }

    // 학교 한 곳의 기간별 급식 조회
    public List<NeisMealResponse.MealRow> fetchMeals(String officeCode, String schoolCode, LocalDate from, LocalDate to) {
        // 나이스는 Type=json이어도 Content-Type을 text/html로 줄 때가 있어서 문자열로 받고 직접 변환
        // baseUrl이 .../hub 이므로 경로에는 /hub를 다시 붙이지 않음
        String body = restClient.get().uri(uri -> uri.path("/mealServiceDietInfo")
                        .queryParam("KEY", apiKey)
                        .queryParam("Type", "json")
                        .queryParam("pIndex", 1)
                        .queryParam("pSize", 100)
                        .queryParam("ATPT_OFCDC_SC_CODE", officeCode)
                        .queryParam("SD_SCHUL_CODE", schoolCode)
                        .queryParam("MLSV_FROM_YMD", from.format(YMD))
                        .queryParam("MLSV_TO_YMD", to.format(YMD))
                        .build())
                .retrieve()
                .body(String.class);
        if (body == null || body.isBlank()) {
            throw new IllegalStateException("나이스 급식 응답이 비어 있습니다.");
        }

        NeisMealResponse response = jsonMapper.readValue(body, NeisMealResponse.class);
        // 맨 바깥에 RESULT만 있으면: 데이터 없음 또는 오류
        if (response.result() != null) {
            if (NO_DATA.equals(response.result().code())) {
                return List.of();
            }
            throw new IllegalStateException("나이스 급식 조회 실패: " + response.result().code() + " " + response.result().message());
        }
        return response.rows();
    }
}