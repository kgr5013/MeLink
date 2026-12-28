package backend.spring.melinkbackend.admin.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ModerationViewController {
    @GetMapping("/admin/review")
    public String review() {
        return "admin/review";
    }

    @GetMapping("/admin/posts")
    public String posts(Model model) {
        model.addAttribute("reports", false);
        return "admin/moderation";
    }

    @GetMapping("/admin/reports")
    public String reports(Model model) {
        model.addAttribute("reports", true);
        return "admin/moderation";
    }
}
