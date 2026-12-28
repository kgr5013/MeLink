package backend.spring.melinkbackend.meal.service;

import backend.spring.melinkbackend.common.crypto.AllergyCipher;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MealAllergyCodeParser {
    private final AllergyCipher cipher;

    public List<Integer> parse(long memberId, String allergyCodesEnc) {
        return cipher.decrypt(memberId, allergyCodesEnc);
    }
}
