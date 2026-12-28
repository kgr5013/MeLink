package backend.spring.melinkbackend.payment.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.payment.dto.BillingConfirmRequest;
import backend.spring.melinkbackend.payment.dto.OrderResponse;
import backend.spring.melinkbackend.payment.dto.PaymentHistoryResponse;
import backend.spring.melinkbackend.payment.dto.SubscribeResult;
import backend.spring.melinkbackend.payment.dto.SubscriptionStatusResponse;
import backend.spring.melinkbackend.payment.service.PaymentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/order")
    public ApiResponse<OrderResponse> createOrder(@AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("주문 생성 성공", paymentService.createOrder(memberId));
    }

    @PostMapping("/billing/confirm")
    public ApiResponse<SubscribeResult> confirmBilling(
            @AuthenticationPrincipal(expression = "memberId") Long memberId,
            @RequestBody BillingConfirmRequest request) {
        return ApiResponse.success("빌링 처리 완료", paymentService.confirmBillingAndSubscribe(memberId, request));
    }

    // WBS-PAYMENT-012: 구독 관리 화면 - 현재 상태 조회
    @GetMapping("/subscription")
    public ApiResponse<SubscriptionStatusResponse> getSubscriptionStatus(
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("구독 상태 조회 성공", paymentService.getStatus(memberId));
    }

    // WBS-PAYMENT-012: 구독 해지
    @PostMapping("/subscription/cancel")
    public ApiResponse<Void> cancelSubscription(@AuthenticationPrincipal(expression = "memberId") Long memberId) {
        paymentService.cancelSubscription(memberId);
        return ApiResponse.success("구독이 해지되었습니다.", null);
    }

    // WBS-PAYMENT-012: 결제 이력 조회
    @GetMapping("/history")
    public ApiResponse<List<PaymentHistoryResponse>> getPaymentHistory(
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("결제 이력 조회 성공", paymentService.getPaymentHistory(memberId));
    }
}
