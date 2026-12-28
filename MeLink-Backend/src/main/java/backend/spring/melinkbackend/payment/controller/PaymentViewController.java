package backend.spring.melinkbackend.payment.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PaymentViewController {

    @Value("${toss.client-key}")
    private String tossClientKey;

    @GetMapping("/subscription")
    public String subscription(Model model) {
        model.addAttribute("tossClientKey", tossClientKey);
        return "payment/subscription";
    }

    @GetMapping("/subscription/success")
    public String success(Model model) {
        model.addAttribute("mode", "success");
        return "payment/result";
    }

    @GetMapping("/subscription/fail")
    public String fail(Model model) {
        model.addAttribute("mode", "fail");
        return "payment/result";
    }

    @GetMapping("/mypage/subscription")
    public String manage() {
        return "payment/manage";
    }
}
