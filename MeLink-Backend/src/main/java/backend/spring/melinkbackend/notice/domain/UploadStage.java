package backend.spring.melinkbackend.notice.domain;

// 사진 업로드 진행 단계
public enum UploadStage {
    OCR,          // 글자 인식
    MASKING,      // 개인정보 가림
    SUMMARY,      // AI 정리
    COMPLETED,
    UNREADABLE,   // 글자가 너무 적어 다시 찍어야 함
    FAILED        // 글자 인식·가림 중 오류. 저장된 것이 없어 다시 올려야 함
}
