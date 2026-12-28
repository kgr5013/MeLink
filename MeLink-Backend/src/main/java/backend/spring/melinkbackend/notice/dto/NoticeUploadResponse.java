package backend.spring.melinkbackend.notice.dto;

// 업로드 접수 결과. 화면은 uploadId로 진행 상태를 조회한다.
public record NoticeUploadResponse(String uploadId) {
}
