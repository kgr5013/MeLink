package backend.spring.melinkbackend.feed.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.feed.dto.FeedPageResponse;
import backend.spring.melinkbackend.feed.dto.FeedSideResponse;
import backend.spring.melinkbackend.feed.service.FeedService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 홈 피드 API (회원 전용)
@RestController
@RequiredArgsConstructor
public class FeedController {

    private final FeedService feedService;

    // GET /api/feed?type=ALL&sort=LATEST&page=0&size=10
    // type: ALL / NOTICE(가정통신문) / DIARY(알림장) / MEAL(급식) / POST(학부모 게시판)
    // sort: LATEST(최신순) / POPULAR(인기순)
    @GetMapping("/api/feed")
    public ApiResponse<FeedPageResponse> findFeed(
            @RequestParam(defaultValue = "ALL") String type,
            @RequestParam(defaultValue = "LATEST") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer size,
            Locale locale,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("피드 조회 성공", feedService.findFeed(memberId, type, sort, locale.getLanguage(), page, size));
    }

    // GET /api/feed/side   마감 임박 할 일 · 오늘 급식 · 내 팔로우 학교
    @GetMapping("/api/feed/side")
    public ApiResponse<FeedSideResponse> findSide(
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("피드 사이드 조회 성공", feedService.findSide(memberId));
    }
}