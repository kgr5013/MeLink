package backend.spring.melinkbackend.notice.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.notice.domain.UploadNoticeType;
import backend.spring.melinkbackend.notice.dto.NoticeUploadResponse;
import backend.spring.melinkbackend.notice.dto.NoticeUploadStatusResponse;
import backend.spring.melinkbackend.notice.service.NoticeUploadService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// 가정통신문·알림장 사진 업로드 (유료 전용)
@RestController
@RequiredArgsConstructor
public class NoticeUploadController {

    private final NoticeUploadService noticeUploadService;

    // 빠진 값은 서비스에서 확인해 무엇이 빠졌는지 알려 준다.
    @PostMapping(value = "/api/letters/uploads", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<NoticeUploadResponse> upload(
            @RequestParam(required = false) UploadNoticeType noticeType,
            @RequestParam(required = false) Long schoolId,
            @RequestParam(defaultValue = "false") boolean confirmed,
            @RequestParam(required = false) List<MultipartFile> files,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("사진을 받았습니다.",
                noticeUploadService.upload(memberId, noticeType, schoolId, confirmed, files));
    }

    @GetMapping("/api/letters/uploads/{uploadId}")
    public ApiResponse<NoticeUploadStatusResponse> findStatus(
            @PathVariable String uploadId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("업로드 진행 상태 조회 성공",
                noticeUploadService.findStatus(memberId, uploadId));
    }

    // 상세 화면에서 삭제 버튼을 보여 줄지 정한다.
    @GetMapping("/api/letters/uploads/{noticeId}/mine")
    public ApiResponse<Boolean> isMyUpload(
            @PathVariable Long noticeId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("내가 올린 통신문인지 확인 성공",
                noticeUploadService.isMyUpload(memberId, noticeId));
    }

    @DeleteMapping("/api/letters/uploads/{noticeId}")
    public ApiResponse<Void> deleteUpload(
            @PathVariable Long noticeId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        noticeUploadService.deleteUpload(memberId, noticeId);
        return ApiResponse.success("통신문을 삭제했습니다.", null);
    }
}
