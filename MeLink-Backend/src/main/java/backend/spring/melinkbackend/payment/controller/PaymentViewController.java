package backend.spring.melinkbackend.payment.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

// 결제/구독 화면: WBS-PAYMENT-001(요금제 비교·구독 신청), -003(카드 등록창 호출 결과 처리), -006(결제 결과 안내)
// 실제 구독 여부·결제 데이터는 화면의 JS가 /api/payments/** 로 가져온다 (다른 도메인의 *PageController와 동일한 패턴).
@Controller
public class PaymentViewController {

    // 자동결제(빌링) 전용 클라이언트 키. test_ck_ 또는 live_ck_ 로 시작한다.
    @Value("${toss.client-key}")
    private String tossClientKey;

    // GET /subscription -> templates/payment/subscription.html
    // 로그인 전 회원도 볼 수 있어야 해서 SecurityConfig에 permitAll로 등록돼 있다.
    @GetMapping("/subscription")
    public String subscription(Model model) {
        model.addAttribute("tossClientKey", tossClientKey);
        return "payment/subscription";
    }

    // 토스 카드 등록창에서 성공하면 돌아오는 주소 (successUrl)
    @GetMapping("/subscription/success")
    public String success(Model model) {
        model.addAttribute("mode", "success");
        return "payment/result";
    }

    // 토스 카드 등록창에서 취소·실패하면 돌아오는 주소 (failUrl)
    @GetMapping("/subscription/fail")
    public String fail(Model model) {
        model.addAttribute("mode", "fail");
        return "payment/result";
    }
}
