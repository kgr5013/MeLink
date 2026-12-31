package backend.spring.melinkbackend.ai.service;

import backend.spring.melinkbackend.ai.client.GeminiClient;
import backend.spring.melinkbackend.ai.dto.MealDescriptionResponse;
import backend.spring.melinkbackend.ai.dto.MealMenu;
import backend.spring.melinkbackend.ai.mapper.AiMealMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiMealServiceImpl implements AiMealService {

    private final GeminiClient geminiClient;
    private final AiMealMapper aiMealMapper;
    private static final int BATCH_SIZE = 20;

    private static final String MENU_PROMPT = """
            너는 한국 학교 급식 메뉴를 베트남 학부모에게 설명하는 도우미다.
            줄마다 하나씩 적힌 한국어 메뉴를 빠짐없이 처리한다.
            - menuNameKo: 받은 메뉴 이름을 한 글자도 바꾸지 않고 그대로 쓴다.
            - menuNameVi: 베트남 사람이 이해하기 쉬운 베트남어 메뉴 이름을 쓴다.
            - ingredientDescriptionKo: 이 메뉴에 보통 들어가는 주요 재료 이름을 2~4개 넣어 쉬운 한국어 한 문장으로 쓴다.
            - ingredientDescriptionVi: ingredientDescriptionKo와 같은 내용을 베트남어 한 문장으로 쓴다.
            - 알레르기나 안전 여부는 절대 언급하지 않는다.
            """;

    @Override
    public int translatePendingMenus() {
        aiMealMapper.copyKnownMenus();
        List<String> pendingMenuNames = aiMealMapper.findPendingMenuNames(BATCH_SIZE);
        if (pendingMenuNames.isEmpty())
            return 0;

        MealDescriptionResponse response = geminiClient.ask(MENU_PROMPT,
                String.join("\n", pendingMenuNames),
                MealDescriptionResponse.class);

        if (response == null || response.menus() == null) {
            log.warn("급식 메뉴 번역 응답이 비어 있습니다. 요청 {}개", pendingMenuNames.size());
            return 0;
        }

        int count = 0;
        for (MealMenu mealMenu : response.menus()) {
            if (mealMenu.menuNameVi() == null || mealMenu.menuNameVi().isBlank()) {
                continue;
            }
            count += aiMealMapper.saveMenu(
                    mealMenu.menuNameKo(),
                    mealMenu.menuNameVi(),
                    mealMenu.ingredientDescriptionKo(),
                    mealMenu.ingredientDescriptionVi()
            );
        }
        log.info("급식 메뉴 번역 완료. 요청 {}개, 저장 {}건", pendingMenuNames.size(), count);
        return count;
    }
}
