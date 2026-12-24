package backend.spring.melinkbackend.payment.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

// billing_keys 테이블과 1:1
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BillingKey {

    private Long billingKeyId;
    private Long memberId;
    private String billingKey;       // 토스페이먼츠 발급 빌링키 (암호화하여 저장)
    private String cardCompany;
    private String cardNumberMasked;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 토스 빌링키 발급 응답을 받아 새로 저장할 빌링키 (ID·일시는 DB가 채움)
    public static BillingKey register(Long memberId, String billingKey, String cardCompany, String cardNumberMasked) {
        return new BillingKey(null, memberId, billingKey, cardCompany, cardNumberMasked, true, null, null);
    }
}
