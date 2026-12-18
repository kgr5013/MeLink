package backend.spring.melinkbackend.school.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// 학교 화면 이동만 담당. 데이터는 화면 JS가 /api/schools 를 호출해서 가져온다.
@Controller
public class SchoolViewController {

    @GetMapping("/schools")
    public String schoolList() {
        return "school/list";
    }

    @GetMapping("/schools/{schoolId}")
    public String schoolDetail(@PathVariable Long schoolId, Model model) {
        model.addAttribute("schoolId", schoolId);
        return "school/detail";
    }
}
