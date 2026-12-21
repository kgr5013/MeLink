package backend.spring.melinkbackend.ai.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LetterCategory {

    APPLICATION("신청"),
    REPLY("회신"),
    CONSENT("동의"),
    EVENT("행사"),
    NOTICE("안내");

    private final String label;

    public static LetterCategory fromLabel(String value) {
        for (LetterCategory category : values()) {
            if (category.label.equals(value) || category.name().equalsIgnoreCase(value)) {
                return category;
            }
        }
        return NOTICE;
    }
}