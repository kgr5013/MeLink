package backend.spring.melinkbackend.post.mapper;

import backend.spring.melinkbackend.post.domain.Post;
import backend.spring.melinkbackend.post.dto.PostDetailResponse;
import backend.spring.melinkbackend.post.dto.PostSummaryResponse;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PostMapper {

    void savePost(Post post);

    Post findPostById(@Param("postId") Long postId);

    PostDetailResponse findPostDetail(@Param("postId") Long postId, @Param("memberId") Long memberId);

    // schoolIds 중 하나에 속한 글을 최신순으로 조회
    List<PostSummaryResponse> findAllPostsBySchoolIds(@Param("schoolIds") List<Long> schoolIds,
                                                      @Param("memberId") Long memberId,
                                                      @Param("limit") int limit,
                                                      @Param("offset") int offset);

    int updatePost(@Param("postId") Long postId,
                   @Param("title") String title,
                   @Param("content") String content);

    int deletePost(@Param("postId") Long postId);
}