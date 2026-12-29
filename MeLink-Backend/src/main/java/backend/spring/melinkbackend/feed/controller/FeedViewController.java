package backend.spring.melinkbackend.feed.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// 피드 화면 이동만 담당. 데이터는 화면 JS가 /api/feed 를 호출해서 가져온다.
@Controller
public class FeedViewController {

    @GetMapping("/feed")
    public String feed() {
        return "feed/list";
    }
}