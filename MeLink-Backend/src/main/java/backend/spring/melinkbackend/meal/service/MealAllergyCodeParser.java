package backend.spring.melinkbackend.meal.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

// children.allergy_codes_enc 값을 알레르기 번호 목록으로 바꿈
@Component
public class MealAllergyCodeParser {

    // TODO 암호화 모듈(WBS-COMMON-003) 나오면 복호화 먼저 하고 나서 나누기
    public List<Integer> parse(String allergyCodesEnc) {
        List<Integer> numbers = new ArrayList<>();
        if (allergyCodesEnc == null || allergyCodesEnc.isBlank()) {
            return numbers;
        }

        String plain = allergyCodesEnc;   // 지금은 평문 "1,5,6" 가정

        String[] parts = plain.split(",");
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i].trim();
            if (part.isEmpty()) {
                continue;
            }
            try {
                numbers.add(Integer.parseInt(part));
            } catch (NumberFormatException e) {
                // 숫자가 아닌 값은 건너뜀
            }
        }
        return numbers;
    }
}