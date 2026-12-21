package backend.spring.melinkbackend.admin.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminMemberViewController {
    @GetMapping("/admin/users")
    public String users(@AuthenticationPrincipal(expression = "memberId") Long adminId, Model model) {
        model.addAttribute("adminId", adminId);
        return "admin/users";
    }
}
