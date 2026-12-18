package backend.spring.melinkbackend.post.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

// 게시판 화면 이동만 담당. 데이터는 화면 JS가 /api/posts 를 호출해서 가져온다.
@Controller
public class PostViewController {

    // 목록: /posts (팔로우한 모든 학교) 또는 /posts?schoolId=3 (한 학교)
    @GetMapping("/posts")
    public String postList(@RequestParam(required = false) Long schoolId, Model model) {
        model.addAttribute("schoolId", schoolId);
        return "post/list";
    }

    // 작성: /posts/new?schoolId=3
    @GetMapping("/posts/new")
    public String postCreateForm(@RequestParam(required = false) Long schoolId, Model model) {
        model.addAttribute("schoolId", schoolId);
        model.addAttribute("postId", null);
        return "post/form";
    }

    // 수정: 작성 화면을 같이 쓴다
    @GetMapping("/posts/{postId}/edit")
    public String postEditForm(@PathVariable Long postId, Model model) {
        model.addAttribute("schoolId", null);
        model.addAttribute("postId", postId);
        return "post/form";
    }

    @GetMapping("/posts/{postId}")
    public String postDetail(@PathVariable Long postId, Model model) {
        model.addAttribute("postId", postId);
        return "post/detail";
    }
}
