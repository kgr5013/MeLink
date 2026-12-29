package backend.spring.melinkbackend.feed.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

// 피드 카드 한 장. 가정통신문(NOTICE) · 알림장(DIARY) · 급식(MEAL) · 게시글(POST)을 같은 모양으로 담는다.
public record FeedItemResponse(
        String itemType,        // NOTICE / DIARY / MEAL / POST
        Long itemId,            // notice_id / meal_id / post_id
        Long schoolId,
        String schoolName,
        String title,
        String summary,         // 소식: 화면 언어의 AI 요약 / 급식: 메뉴 목록 / 게시글: 본문 앞부분
        String category,
        LocalDate dueDate,      // 마감일 (없으면 null)
        boolean replyRequired,  // 회신 필요 여부
        String authorNickname,  // 게시글 작성자
        Integer authorGrade,    // 게시글 작성자 자녀 학년 (없으면 null)
        int likeCount,
        int commentCount,
        LocalDateTime createdAt
) {
}