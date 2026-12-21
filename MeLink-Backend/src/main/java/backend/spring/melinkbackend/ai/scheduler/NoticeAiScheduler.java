package backend.spring.melinkbackend.ai.scheduler;

import backend.spring.melinkbackend.ai.dto.PendingNotice;
import backend.spring.melinkbackend.ai.mapper.AiMapper;
import backend.spring.melinkbackend.ai.service.AiLetterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NoticeAiScheduler {

    private static final int BATCH_SIZE = 5;
    private final AiMapper aiMapper;
    private final AiLetterService aiLetterService;

    @Scheduled(fixedDelay = 60_000)
    public void processPendingNotices() {
        List<PendingNotice> pendingNotices = aiMapper.findPendingNotices(BATCH_SIZE);
        pendingNotices.forEach(this::processOne);
    }     // 목록을 가져와 한 건씩 processOne 호출

    private void processOne(PendingNotice notice) {
        aiMapper.markProcessing(notice.noticeId());
        aiLetterService.analyzeAndSave(notice.noticeId(), notice.originalText(), notice.publishedAt().toLocalDate());
        aiLetterService.summarizeAndSave(notice.noticeId(), notice.originalText());
    } // markProcessing → analyzeAndSave → summarizeAndSave → 상태 변경
}
