package backend.spring.melinkbackend.notice.service;

import backend.spring.melinkbackend.ai.domain.NoticeProcessingStatus;
import backend.spring.melinkbackend.notice.client.OnulTimeClient;
import backend.spring.melinkbackend.notice.domain.Notices;
import backend.spring.melinkbackend.notice.domain.Schools;
import backend.spring.melinkbackend.notice.dto.NoticeResponse;
import backend.spring.melinkbackend.notice.mapper.NoticeMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoticesServiceImpl implements NoticesService {

    private static final String LETTER_BOARD = "가정통신문";
    private static final String NEW_POST_LABEL = "새로운 글";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final NoticeMapper noticeMapper;
    private final OnulTimeClient onulTimeClient;
    private final NoticeOcrService noticeOcrService;
    private final PersonalInfoMasker masker;

    @Override
    public List<Schools> findFollowedSchools() {
        return noticeMapper.findFollowedSchools();
    }

    // 매주 월~금 오후 8시에 팔로우한 학교의 가정통신문 업데이트
    @Scheduled(cron = "0 0 20 * * MON-FRI", zone = "Asia/Seoul")
    @Override
    public void fetchNotices() {
        for (Schools school : findFollowedSchools()) {
            try {
                fetchSchoolNotices(school);
            } catch (Exception e) {
                log.error("{} 가정통신문 목록 조회 실패", school.getSchoolName(), e);
            }
        }
    }

    private void fetchSchoolNotices(Schools school) {
        NoticeResponse response = onulTimeClient.fetchNotice(school.getOfficeCode(), school.getSchoolCode());
        if (response == null || response.notices() == null) {
            throw new IllegalStateException("오늘시간표 응답에 글 목록이 없습니다.");
        }

        for (NoticeResponse.Item item : response.notices()) {
            if (!LETTER_BOARD.equals(item.boardName())) {
                continue;
            }
            // 한 건이 실패해도 나머지는 계속 처리한다. 실패한 글은 저장되지 않아 다음 실행 때 다시 시도한다.
            try {
                saveNotice(school, item);
            } catch (Exception e) {
                log.error("{} 가정통신문 처리 실패. nttSn={}", school.getSchoolName(), item.nttSn(), e);
            }
        }
    }

    private void saveNotice(Schools school, NoticeResponse.Item item) {
        if (item.nttSn() == null || item.nttSn().isBlank()) {
            throw new IllegalStateException("글 번호가 없습니다.");
        }
        String externalId = school.getSchoolCode() + "-" + item.nttSn();
        if (noticeMapper.existsByExternalId(externalId)) {
            return;
        }

        LocalDateTime publishedAt = parseDate(item.date());
        if (!isPublishedAfterFollow(school, publishedAt)) {
            return;
        }

        Optional<String> originalText = noticeOcrService.extract(item);
        if (originalText.isEmpty()) {
            log.warn("{} 가정통신문에 읽을 수 있는 내용이 없어 건너뜁니다. nttSn={}", school.getSchoolName(), item.nttSn());
            return;
        }

        Notices notice = new Notices();
        notice.setExternalId(externalId);
        notice.setSchoolId(school.getSchoolId());
        notice.setNoticeType("LETTER");
        notice.setTitle(masker.mask(cleanTitle(item.title())));
        notice.setSourceType("API");
        notice.setSourceUrl(item.detailUrl());
        notice.setOriginalText(originalText.get());
        notice.setPersonalInfoRemoved(true);
        notice.setVisibility("SCHOOL");
        notice.setProcessingStatus(NoticeProcessingStatus.TEXT_READY.name());
        notice.setPublishedAt(publishedAt);
        noticeMapper.postNotice(notice);
    }

    // 게시일에는 시각이 없어 날짜로만 비교한다. 팔로우한 당일에 올라온 글은 포함한다.
    // 게시일을 알 수 없는 글은 팔로우 이전 글일 수 있어 저장하지 않는다.
    private boolean isPublishedAfterFollow(Schools school, LocalDateTime publishedAt) {
        return publishedAt != null
                && !publishedAt.toLocalDate().isBefore(school.getFirstFollowedAt().toLocalDate());
    }

    // 학교 홈페이지의 새 글 표시가 제목 끝에 붙어 오는 경우가 있다.
    private String cleanTitle(String title) {
        String cleaned = title.strip();
        return cleaned.endsWith(NEW_POST_LABEL)
                ? cleaned.substring(0, cleaned.length() - NEW_POST_LABEL.length()).strip()
                : cleaned;
    }

    private LocalDateTime parseDate(String date) {
        if (date == null) {
            log.warn("게시일이 없는 가정통신문입니다.");
            return null;
        }
        try {
            return LocalDate.parse(date.strip(), DATE_FORMAT).atStartOfDay();
        } catch (DateTimeParseException e) {
            log.warn("게시일 형식이 올바르지 않습니다: {}", date);
            return null;
        }
    }
}
