package backend.spring.melinkbackend.todo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// 할 일 화면 (데이터는 todo-list.js가 API로 가져온다)
@Controller
public class TodoViewController {

    @GetMapping("/tasks")
    public String list() {
        return "todo/list";
    }
}
