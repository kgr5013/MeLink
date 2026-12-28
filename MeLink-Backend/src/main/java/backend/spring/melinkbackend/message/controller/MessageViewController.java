package backend.spring.melinkbackend.message.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// 쪽지함 화면 이동만 담당. 데이터는 화면 JS가 /api/messages 를 호출해서 가져온다.
@Controller
public class MessageViewController {

    // /messages 또는 /messages?partnerId=5 (그 회원과의 대화를 바로 연다)
    @GetMapping("/messages")
    public String messageBox() {
        return "message/box";
    }
}