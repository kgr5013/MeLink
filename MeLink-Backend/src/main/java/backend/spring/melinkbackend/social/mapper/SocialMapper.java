package backend.spring.melinkbackend.social.mapper;

import backend.spring.melinkbackend.social.domain.Comment;
import backend.spring.melinkbackend.social.dto.CommentRow;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SocialMapper {

    // ===== 좋아요 =====
    boolean existsPostLike(@Param("postId") Long postId, @Param("memberId") Long memberId);

    void savePostLike(@Param("postId") Long postId, @Param("memberId") Long memberId);

    int deletePostLike(@Param("postId") Long postId, @Param("memberId") Long memberId);

    int countPostLikes(@Param("postId") Long postId);

    // ===== 댓글 =====
    void saveComment(Comment comment);

    Comment findCommentById(@Param("commentId") Long commentId);

    List<CommentRow> findAllCommentsByPostId(@Param("postId") Long postId);

    int updateComment(@Param("commentId") Long commentId, @Param("content") String content);

    int deleteComment(@Param("commentId") Long commentId);
}