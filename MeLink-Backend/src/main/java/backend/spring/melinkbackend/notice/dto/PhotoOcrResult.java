package backend.spring.melinkbackend.notice.dto;

// 사진에서 옮겨 적은 제목과 본문. 읽지 못하면 비어 있다.
public record PhotoOcrResult(String title, String originalText) {
}
