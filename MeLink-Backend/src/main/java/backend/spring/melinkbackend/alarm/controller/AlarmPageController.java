package backend.spring.melinkbackend.alarm.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AlarmPageController {

    @GetMapping("/notifications")
    public String alarmPage() {
        return "alarm/list";
    }
}