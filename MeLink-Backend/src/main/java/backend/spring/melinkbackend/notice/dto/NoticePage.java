package backend.spring.melinkbackend.notice.dto;

import java.util.List;

// 학교 홈페이지 상세 페이지의 본문 글과 본문 이미지 주소
public record NoticePage(String text, List<String> imageUrls) {
}
