package backend.spring.melinkbackend.notice.dto;

import backend.spring.melinkbackend.notice.domain.UploadStage;

// noticeId는 저장이 끝난 SUMMARY 단계부터 있다.
public record NoticeUploadStatusResponse(UploadStage stage, Long noticeId, boolean summaryFailed) {
}
