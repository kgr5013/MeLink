package backend.spring.melinkbackend.notice.controller;

import backend.spring.melinkbackend.notice.service.NoticeUploadService;
import backend.spring.melinkbackend.school.service.SchoolFollowService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

// 사진 업로드 화면 (SCR-08)
@Controller
@RequiredArgsConstructor
public class NoticeUploadViewController {

    private final NoticeUploadService noticeUploadService;
    private final SchoolFollowService schoolFollowService;

    @GetMapping("/letters/upload")
    public String uploadForm(@AuthenticationPrincipal(expression = "memberId") Long memberId, Model model) {
        model.addAttribute("premium", noticeUploadService.isPremium(memberId));
        model.addAttribute("schools", schoolFollowService.findAllFollows(memberId));
        return "letter/upload";
    }
}
