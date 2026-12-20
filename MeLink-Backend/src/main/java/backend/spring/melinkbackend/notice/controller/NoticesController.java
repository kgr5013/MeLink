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

}
