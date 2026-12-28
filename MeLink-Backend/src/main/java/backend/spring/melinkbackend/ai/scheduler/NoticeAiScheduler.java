package backend.spring.melinkbackend.ai.scheduler;

import backend.spring.melinkbackend.ai.domain.NoticeProcessingStatus;
import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.PendingNotice;
import backend.spring.melinkbackend.ai.mapper.AiMapper;
import backend.spring.melinkbackend.ai.service.AiLetterService;
import backend.spring.melinkbackend.ai.service.AiTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NoticeAiScheduler {

    private static final int BATCH_SIZE = 5;
    private static final int MAX_RETRY = 2;
    private final AiMapper aiMapper;
    private final AiLetterService aiLetterService;
    private final AiTaskService aiTaskService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void processPendingNotices() {
        aiMapper.requeueFailedNotices(MAX_RETRY);
        List<PendingNotice> pendingNotices = aiMapper.findPendingNotices(BATCH_SIZE);
        pendingNotices.forEach(this::processOne);
    }     // 목록을 가져와 한 건씩 processOne 호출

    private void processOne(PendingNotice notice) {
        Long noticeId = notice.noticeId();
        String originText = notice.originalText();
        if (aiMapper.markProcessing(noticeId) == 0)
            return;
        try {
            LocalDate publishedDate = notice.publishedAt() == null ? LocalDate.now() : notice.publishedAt().toLocalDate();

            LetterAnalysis letterAnalysis = aiLetterService.analyzeAndSave(noticeId, originText, publishedDate);

            aiLetterService.summarizeAndSave(noticeId, notice.title(), originText);
            aiTaskService.createTasks(noticeId, letterAnalysis);

            aiMapper.updateNoticeStatus(noticeId, NoticeProcessingStatus.COMPLETED.name());
        } catch (Exception e) {
            aiMapper.updateNoticeStatus(noticeId, NoticeProcessingStatus.FAILED.name());
            log.error("가정통신문 AI 처리 실패. noticeId={}", noticeId, e);
        }
    } // markProcessing → analyzeAndSave → summarizeAndSave → 상태 변경
}
