package backend.spring.melinkbackend.payment.service;

import backend.spring.melinkbackend.payment.mapper.PaymentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentMapper paymentMapper;

    /**
     * school 도메인 SchoolMapper.isPremiumMember() 임시 쿼리를 대체하는 메서드.
     * 완성 후 이가희님께 공유 → SchoolMapper의 TODO 주석과 쿼리 삭제 요청할 것.
     */
    @Transactional(readOnly = true)
    public boolean isPremiumMember(Long memberId) {
        return paymentMapper.isPremiumMember(memberId);
    }

    // TODO: 토스페이먼츠 빌링키 발급·자동결제 승인 연동 후 결제/구독 관련 메서드 추가 예정
}
