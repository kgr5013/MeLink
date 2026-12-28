package backend.spring.melinkbackend.notice.service;

import backend.spring.melinkbackend.ai.domain.NoticeProcessingStatus;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.notice.domain.Notices;
import backend.spring.melinkbackend.notice.domain.UploadNoticeType;
import backend.spring.melinkbackend.notice.domain.UploadStage;
import backend.spring.melinkbackend.notice.dto.NoticeUploadResponse;
import backend.spring.melinkbackend.notice.dto.NoticeUploadStatusResponse;
import backend.spring.melinkbackend.notice.dto.PhotoOcrResult;
import backend.spring.melinkbackend.notice.mapper.NoticeUploadMapper;
import backend.spring.melinkbackend.school.mapper.SchoolMapper;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.content.Media;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.JacksonException;

// 가정통신문·알림장 사진 업로드 (FUNC-LETTER-006 ~ 015)
// 사진은 디스크나 DB에 저장하지 않는다. 메모리에만 두고 글자를 읽자마자 버린다.
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeUploadService {

    private static final int MAX_FILE_COUNT = 3;
    // Gemini 요청 하나에 담을 수 있는 크기(20MB)를 넘지 않게 한다. base64로 바꾸면 약 1.33배가 된다.
    private static final long MAX_TOTAL_BYTES = 14L * 1024 * 1024;
    private static final int MIN_TEXT_LENGTH = 30;
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_LOG_LENGTH = 300;
    private static final String UNREADABLE_MARK = "[판독불가]";
    private static final String SOURCE_TYPE = "UPLOAD";
    private static final Duration KEEP_TIME = Duration.ofHours(1);
    private static final DateTimeFormatter TITLE_DATE = DateTimeFormatter.ofPattern("M월 d일");

    private final PhotoOcrService photoOcrService;
    private final PersonalInfoMasker personalInfoMasker;
    private final NoticeUploadMapper noticeUploadMapper;
    private final SchoolMapper schoolMapper;

    // 저장 전 진행 상태. 서버를 다시 켜면 사라지고, 그때는 사진을 다시 올리면 된다.
    private final Map<String, UploadJob> jobs = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    public boolean isPremium(Long memberId) {
        return schoolMapper.isPremiumMember(memberId);
    }

    // ===== 접수 =====

    public NoticeUploadResponse upload(Long memberId, UploadNoticeType noticeType, Long schoolId,
                                       boolean confirmed, List<MultipartFile> files) {
        validateRequest(memberId, noticeType, schoolId, confirmed, files);
        List<Media> photos = readPhotos(files);
        UploadJob job = new UploadJob(memberId, noticeType, schoolId);
        String uploadId = register(job);
        executor.execute(() -> process(job, photos));
        return new NoticeUploadResponse(uploadId);
    }

    private void validateRequest(Long memberId, UploadNoticeType noticeType, Long schoolId,
                                 boolean confirmed, List<MultipartFile> files) {
        if (!isPremium(memberId)) {
            throw new BusinessException(ErrorCode.PAID_ONLY, "사진 업로드는 유료 회원만 이용할 수 있습니다.");
        }
        if (noticeType == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "문서 종류를 선택해 주세요.");
        }
        if (!confirmed) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "개인정보와 공개 범위 안내를 확인해 주세요.");
        }
        if (schoolId == null || !schoolMapper.existsFollow(memberId, schoolId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "팔로우한 학교만 선택할 수 있습니다.");
        }
        if (files == null || files.isEmpty() || files.size() > MAX_FILE_COUNT) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "사진은 1장부터 3장까지 올릴 수 있습니다.");
        }
    }

    private List<Media> readPhotos(List<MultipartFile> files) {
        if (files.stream().mapToLong(MultipartFile::getSize).sum() > MAX_TOTAL_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "사진은 모두 합쳐 14MB까지 올릴 수 있습니다.");
        }
        List<Media> photos = new ArrayList<>();
        for (MultipartFile file : files) {
            byte[] data = readBytes(file);
            photos.add(new Media(detectType(data), new ByteArrayResource(data)));
        }
        return photos;
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "사진을 읽지 못했습니다. 다시 선택해 주세요.");
        }
    }

    // 확장자는 바꿀 수 있어서 파일의 첫 부분으로 형식을 확인한다.
    private MimeType detectType(byte[] data) {
        if (startsWith(data, 0xFF, 0xD8, 0xFF)) {
            return MimeTypeUtils.IMAGE_JPEG;
        }
        if (startsWith(data, 0x89, 'P', 'N', 'G')) {
            return MimeTypeUtils.IMAGE_PNG;
        }
        throw new BusinessException(ErrorCode.INVALID_REQUEST, "JPG, PNG 사진만 올릴 수 있습니다.");
    }

    private boolean startsWith(byte[] data, int... signature) {
        if (data.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((data[i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }

    // 한 회원이 동시에 여러 번 올리지 못하게 한 번에 한 건만 받는다.
    private synchronized String register(UploadJob job) {
        LocalDateTime expired = LocalDateTime.now().minus(KEEP_TIME);
        jobs.values().removeIf(old -> old.createdAt.isBefore(expired));
        if (jobs.values().stream().anyMatch(old -> old.memberId.equals(job.memberId) && old.isReading())) {
            throw new BusinessException(ErrorCode.DUPLICATED, "앞서 올린 사진을 처리하고 있습니다. 잠시 후 다시 올려 주세요.");
        }
        String uploadId = UUID.randomUUID().toString();
        jobs.put(uploadId, job);
        return uploadId;
    }

    // ===== 처리: 글자 인식 → 사진 삭제 → 개인정보 가림 → 저장 =====

    private void process(UploadJob job, List<Media> photos) {
        try {
            PhotoOcrResult result = readText(photos);
            if (isUnreadable(result.originalText())) {
                job.stage = UploadStage.UNREADABLE;
                return;
            }
            job.stage = UploadStage.MASKING;
            // AI가 놓친 전화번호 등을 형식으로 한 번 더 가린다.
            String title = maskTitle(result.title());
            String text = personalInfoMasker.mask(result.originalText().strip());
            saveNotice(job, title, text);
            job.stage = UploadStage.SUMMARY;
        } catch (Exception e) {
            // 읽은 글자에 개인정보가 있을 수 있어 내용은 로그에 남기지 않는다.
            log.error("통신문 사진 처리 실패. memberId={}, stage={}, 원인={}",
                    job.memberId, job.stage, describe(e));
            job.stage = UploadStage.FAILED;
        }
    }

    // 원인을 안쪽까지 한 줄로 적는다. JSON 오류 메시지에는 읽은 글자가 들어 있을 수 있어 이름만 남긴다.
    private String describe(Throwable error) {
        StringBuilder text = new StringBuilder();
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            String message = cause instanceof JacksonException || cause.getMessage() == null ? "" : cause.getMessage();
            text.append(cause.getClass().getSimpleName()).append(": ")
                    .append(message, 0, Math.min(message.length(), MAX_LOG_LENGTH)).append(" / ");
        }
        return text.toString();
    }

    // 성공하든 실패하든 글자 인식이 끝나면 사진을 바로 버린다.
    private PhotoOcrResult readText(List<Media> photos) {
        try {
            return photoOcrService.extract(photos);
        } finally {
            photos.clear();
        }
    }

    private boolean isUnreadable(String text) {
        return text == null
                || text.replace(UNREADABLE_MARK, "").replaceAll("\\s", "").length() < MIN_TEXT_LENGTH;
    }

    private String maskTitle(String title) {
        if (title == null || title.isBlank()) {
            return null;
        }
        String masked = personalInfoMasker.mask(title.strip().replaceAll("\\s+", " "));
        return masked.length() > MAX_TITLE_LENGTH ? masked.substring(0, MAX_TITLE_LENGTH) : masked;
    }

    // TEXT_READY로 저장하면 NoticeAiScheduler가 1분 안에 가져가 정리문과 할 일을 만든다.
    private void saveNotice(UploadJob job, String title, String text) {
        LocalDateTime now = LocalDateTime.now();
        Notices notice = new Notices();
        notice.setSchoolId(job.schoolId);
        notice.setUploaderId(job.memberId);
        notice.setNoticeType(job.noticeType.name());
        notice.setTitle(title != null ? title
                : now.format(TITLE_DATE) + " " + job.noticeType.getLabel());
        notice.setSourceType(SOURCE_TYPE);
        notice.setOriginalText(text);
        notice.setPersonalInfoRemoved(true);
        notice.setVisibility(job.noticeType.getVisibility());
        notice.setProcessingStatus(NoticeProcessingStatus.TEXT_READY.name());
        notice.setPublishedAt(now);
        noticeUploadMapper.saveUploadedNotice(notice);
        job.noticeId = notice.getNoticeId();
    }

    // ===== 진행 상태 조회 (올린 본인만) =====

    public NoticeUploadStatusResponse findStatus(Long memberId, String uploadId) {
        UploadJob job = jobs.get(uploadId);
        if (job == null || !job.memberId.equals(memberId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "업로드 기록을 찾을 수 없습니다.");
        }
        if (job.stage != UploadStage.SUMMARY) {
            return new NoticeUploadStatusResponse(job.stage, null, false);
        }
        String status = noticeUploadMapper.findProcessingStatus(job.noticeId);
        boolean completed = NoticeProcessingStatus.COMPLETED.name().equals(status);
        return new NoticeUploadStatusResponse(
                completed ? UploadStage.COMPLETED : UploadStage.SUMMARY,
                job.noticeId,
                NoticeProcessingStatus.FAILED.name().equals(status));
    }

    // ===== 내가 올린 통신문 삭제 =====
    // 구독이 끝난 뒤에도 내가 올린 것은 지울 수 있게 유료 확인은 하지 않는다.

    public boolean isMyUpload(Long memberId, Long noticeId) {
        return noticeUploadMapper.existsMyUpload(memberId, noticeId, SOURCE_TYPE);
    }

    // 통신문에서 만든 할 일과 정리 결과도 함께 지운다. 캘린더에 등록된 일정은 다음 동기화 때 지워진다.
    @Transactional
    public void deleteUpload(Long memberId, Long noticeId) {
        String status = noticeUploadMapper.findMyUploadStatusForUpdate(memberId, noticeId, SOURCE_TYPE);
        if (status == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "삭제할 통신문을 찾을 수 없습니다.");
        }
        if (NoticeProcessingStatus.PROCESSING.name().equals(status)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "지금 정리하고 있는 통신문입니다. 잠시 후 다시 삭제해 주세요.");
        }
        noticeUploadMapper.detachCalendarEvents(noticeId);
        noticeUploadMapper.deleteTasks(noticeId);
        noticeUploadMapper.deleteAiResult(noticeId);
        noticeUploadMapper.deleteNotice(noticeId);
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    // 업로드 한 건의 진행 상태. 처리하는 쪽과 조회하는 쪽이 달라 volatile로 둔다.
    @RequiredArgsConstructor
    private static class UploadJob {
        private final Long memberId;
        private final UploadNoticeType noticeType;
        private final Long schoolId;
        private final LocalDateTime createdAt = LocalDateTime.now();
        private volatile UploadStage stage = UploadStage.OCR;
        private volatile Long noticeId;

        private boolean isReading() {
            return stage == UploadStage.OCR || stage == UploadStage.MASKING;
        }
    }
}
