package backend.spring.melinkbackend.meal.dto;

// 알레르기 1개: 번호 + 한국어 + 베트남어 (allergy_items 고정 매핑)
public record MealAllergyResponse(int number, String nameKo, String nameVi) {

}