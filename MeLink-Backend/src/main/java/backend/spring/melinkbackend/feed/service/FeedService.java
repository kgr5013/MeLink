package backend.spring.melinkbackend.feed.service;

import backend.spring.melinkbackend.feed.dto.FeedMealItemResponse;
import backend.spring.melinkbackend.feed.dto.FeedMealResponse;
import backend.spring.melinkbackend.feed.dto.FeedPageResponse;
import backend.spring.melinkbackend.feed.dto.FeedSideResponse;
import backend.spring.melinkbackend.feed.mapper.FeedMapper;
import backend.spring.melinkbackend.school.service.SchoolFollowService;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 홈 피드 (FUNC-FEED-001 ~ 008)
// 팔로우한 학교의 가정통신문 · 알림장 · 급식 · 게시글을 한곳에 모아 보여준다.
@Service
@RequiredArgsConstructor
public class FeedService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int URGENT_TASK_SIZE = 3;
    private static final Set<String> TYPES = Set.of("ALL", "NOTICE", "DIARY", "MEAL", "POST");
    private static final Set<String> SORTS = Set.of("LATEST", "POPULAR", "DEADLINE");

    private final FeedMapper feedMapper;
    private final SchoolFollowService schoolFollowService;

    @Transactional(readOnly = true)
    public FeedPageResponse findFeed(Long memberId, String type, String sort, String lang, int page, Integer size) {
        if (schoolFollowService.findFollowSchoolIds(memberId).isEmpty()) {
            return new FeedPageResponse(false, List.of());
        }
        String feedType = pick(type, TYPES, "ALL");
        String feedSort = pick(sort, SORTS, "LATEST");
        int pageSize = (size == null || size <= 0) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        int offset = Math.max(page, 0) * pageSize;
        return new FeedPageResponse(true, feedMapper.findFeedItems(memberId, feedType, feedSort, lang, pageSize, offset));
    }

    // 상단 마감 임박 할 일 + 오른쪽 오늘 급식 · 내 팔로우 학교
    @Transactional(readOnly = true)
    public FeedSideResponse findSide(Long memberId) {
        FeedMealResponse todayMeal = feedMapper.findTodayMeal(memberId);
        List<FeedMealItemResponse> mealItems = todayMeal == null
                ? List.of()
                : feedMapper.findMealItems(todayMeal.mealId());
        return new FeedSideResponse(
                feedMapper.findUrgentTasks(memberId, URGENT_TASK_SIZE),
                todayMeal,
                mealItems,
                feedMapper.findFollowSchools(memberId),
                feedMapper.isPremiumMember(memberId));
    }

    private String pick(String value, Set<String> allowed, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String upper = value.toUpperCase();
        return allowed.contains(upper) ? upper : defaultValue;
    }
}