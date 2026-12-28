package backend.spring.melinkbackend.feed.mapper;

import backend.spring.melinkbackend.feed.dto.FeedItemResponse;
import backend.spring.melinkbackend.feed.dto.FeedMealItemResponse;
import backend.spring.melinkbackend.feed.dto.FeedMealResponse;
import backend.spring.melinkbackend.feed.dto.FeedSchoolResponse;
import backend.spring.melinkbackend.feed.dto.FeedTaskResponse;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FeedMapper {

    // type: ALL / NOTICE / DIARY / MEAL / POST,  sort: LATEST / POPULAR
    List<FeedItemResponse> findFeedItems(@Param("memberId") Long memberId,
                                         @Param("type") String type,
                                         @Param("sort") String sort,
                                         @Param("lang") String lang,
                                         @Param("limit") int limit,
                                         @Param("offset") int offset);

    List<FeedTaskResponse> findUrgentTasks(@Param("memberId") Long memberId, @Param("limit") int limit);

    FeedMealResponse findTodayMeal(@Param("memberId") Long memberId);

    List<FeedMealItemResponse> findMealItems(@Param("mealId") Long mealId);

    List<FeedSchoolResponse> findFollowSchools(@Param("memberId") Long memberId);

    boolean isPremiumMember(@Param("memberId") Long memberId);
}