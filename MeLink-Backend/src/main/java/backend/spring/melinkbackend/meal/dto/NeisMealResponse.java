package backend.spring.melinkbackend.meal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

/*
 * 나이스 급식 식단 정보(mealServiceDietInfo) 응답
 * 데이터가 있을 때: {"mealServiceDietInfo":[{"head":[...]},{"row":[...]}]}
 * 데이터가 없을 때: {"RESULT":{"CODE":"INFO-200","MESSAGE":"해당하는 데이터가 없습니다."}}
 */

@JsonIgnoreProperties(ignoreUnknown = true) // JSON에 내가 모르는 키 있어도 무시하고 넘어가라는 의미
public record NeisMealResponse(
        @JsonProperty("mealServiceDietInfo") List<Section> sections,
        @JsonProperty("RESULT") Result result
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Section(List<Head> head, List<MealRow> row) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Head(
            @JsonProperty("list_total_count") Integer totalCount,
            @JsonProperty("RESULT") Result result
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(
            @JsonProperty("CODE") String code,
            @JsonProperty("MESSAGE") String message
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MealRow(
            @JsonProperty("MMEAL_SC_NM") String mealType,   // 조식/중식/석식
            @JsonProperty("MLSV_YMD") String mealDate,      // 20261221
            @JsonProperty("DDISH_NM") String dishNames,      // 메뉴<br/>메뉴
            @JsonProperty("CAL_INFO") String calInfo       // 예시 612.3 Kcal
    ) {
    }

    // 여러 section 안의 row를 한 목록으로 모음
    public List<MealRow> rows() {
        List<MealRow> rows = new ArrayList<>();
        if (sections == null) {
            return rows;
        }
        for (int i = 0; i < sections.size(); i++) {
            Section section = sections.get(i);
            List<MealRow> sectionRows = section.row();

            if (sectionRows != null) {
                rows.addAll(sectionRows);
            }
        }
        return rows;
    }
}
