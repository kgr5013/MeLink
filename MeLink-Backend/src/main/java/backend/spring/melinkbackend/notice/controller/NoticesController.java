package backend.spring.melinkbackend.notice.controller;

import backend.spring.melinkbackend.notice.service.NoticesService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/notice")
public class NoticesController {

    private final NoticesService noticesService;

    public NoticesController(NoticesService noticesService) {
        this.noticesService = noticesService;
    }

    @GetMapping("/search")
    public String schoolSearch(@RequestParam String schoolName, Model model) {
        //가져와야 될 거 사용자가 입력한 학교 정보
        // noticesService.searchSchool에 사용자가 입력한 학교 정보를 넘겨서 해당 학교 목록을 화면에 전달
        if (schoolName != null && schoolName.trim().length() >= 2) {
            //searchSchool은 interface가 아니라 service class 가 들어가야 되나?
            model.addAttribute("schools", noticesService.searchSchool(schoolName));
        }
        return "/notice/search";
    }
}
