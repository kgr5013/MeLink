package backend.spring.melinkbackend.meal.service;

import backend.spring.melinkbackend.meal.client.NeisMealClient;
import backend.spring.melinkbackend.meal.domain.MealItem;
import backend.spring.melinkbackend.meal.domain.MealSchoolCode;
import backend.spring.melinkbackend.meal.domain.SchoolMeal;
import backend.spring.melinkbackend.meal.dto.NeisMealResponse;
import backend.spring.melinkbackend.meal.mapper.MealMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class MealSyncService {

    private static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String DEFAULT_MEAL_TYPE = "중식";

    /** "쇠고기미역국 (5.6.16.)" → 이름 / 알레르기 번호 */
    private static final Pattern DISH_WITH_ALLERGY = Pattern.compile("^(.*?)\\s*\\(([0-9.\\s]+)\\)\\s*$");
    /** "612.3 Kcal" → 612.3 */
    private static final Pattern NUMBER = Pattern.compile("[0-9]+(\\.[0-9]+)?");
    /** 메뉴 구분자 <br/> */
    private static final Pattern LINE_BREAK = Pattern.compile("(?i)<br\\s*/?>");

    private final NeisMealClient neisMealClient;
    private final MealMapper mealMapper;

    public List<Long> findFollowedSchoolIds() {
        return mealMapper.findFollowedSchoolIds();
    }

    /** 학교 한 곳의 기간별 급식을 나이스에서 받아 저장하고, 저장한 급식 수를 돌려줌 */
    @Transactional
    public int syncSchoolMeals(Long schoolId, LocalDate from, LocalDate to) {
        MealSchoolCode school = mealMapper.findSchoolCode(schoolId);
        if (school == null) {
            throw new IllegalArgumentException("학교가 없습니다. schoolId=" + schoolId);
        }

        List<NeisMealResponse.MealRow> rows =
                neisMealClient.fetchMeals(school.getOfficeCode(), school.getSchoolCode(), from, to);

        for (NeisMealResponse.MealRow row : rows) {
            saveMeal(schoolId, row);
        }
        log.info("급식 저장 완료 schoolId={} {}~{} {}건", schoolId, from, to, rows.size());
        return rows.size();
    }

    private void saveMeal(Long schoolId, NeisMealResponse.MealRow row) {
        List<String> dishes = splitDishes(row.dishNames());

        SchoolMeal meal = new SchoolMeal();
        meal.setSchoolId(schoolId);
        meal.setMealDate(LocalDate.parse(row.mealDate(), YMD));
        meal.setMealType(row.mealType() != null ? row.mealType() : DEFAULT_MEAL_TYPE);
        meal.setCalories(parseCalories(row.calInfo()));
        meal.setMenuDescription(String.join("\n", dishes));

        mealMapper.upsertSchoolMeal(meal);
        Long mealId = mealMapper.findMealId(meal.getSchoolId(), meal.getMealDate(), meal.getMealType());

        // 메뉴가 바뀌었을 수 있으니 지우고 다시 넣음
        mealMapper.deleteMealItems(mealId);

        for (String dish : dishes) {
            MealItem item = new MealItem();
            item.setMealId(mealId);

            List<Integer> allergyNumbers = new ArrayList<>();
            Matcher matcher = DISH_WITH_ALLERGY.matcher(dish);
            if (matcher.matches()) {
                item.setMenuNameKo(matcher.group(1).trim());
                allergyNumbers = parseAllergyNumbers(matcher.group(2));
            } else {
                item.setMenuNameKo(dish);
            }

            mealMapper.insertMealItem(item);
            if (!allergyNumbers.isEmpty()) {
                mealMapper.insertMealItemAllergies(item.getMealItemId(), allergyNumbers);
            }
        }
    }

    private List<String> splitDishes(String dishNames) {
        if (dishNames == null) return List.of();
        return Arrays.stream(LINE_BREAK.split(dishNames))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    /** "5.6.16." → [5, 6, 16] (1~19만) */
    private List<Integer> parseAllergyNumbers(String text) {
        return Arrays.stream(text.split("\\."))
                .map(String::trim)
                .filter(s -> s.matches("\\d+"))
                .map(Integer::valueOf)
                .filter(n -> n >= 1 && n <= 19)
                .distinct()
                .toList();
    }

    private BigDecimal parseCalories(String calInfo) {
        if (calInfo == null) return null;
        Matcher matcher = NUMBER.matcher(calInfo);
        return matcher.find() ? new BigDecimal(matcher.group()) : null;
    }
}