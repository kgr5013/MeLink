package backend.spring.melinkbackend.social.dto;

// 좋아요 누른 뒤 버튼 상태와 숫자를 바로 바꾸기 위한 응답
public record PostLikeResponse(boolean liked, int likeCount) {
}