package backend.spring.melinkbackend.ai.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class LetterViewController {
    @GetMapping("/letters")
    public String letterList() {
        return "letter/list";
    }

    @GetMapping("/letters/{noticeId}")
    public String letterDetail(@PathVariable Long noticeId, Model model) {
        model.addAttribute("noticeId", noticeId);
        return "letter/detail";
    }
}
