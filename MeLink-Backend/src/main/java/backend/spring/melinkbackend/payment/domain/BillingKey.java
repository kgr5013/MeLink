package backend.spring.melinkbackend.payment.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BillingKey {

    private Long billingKeyId;
    private Long memberId;
    private String billingKey;
    private String cardCompany;
    private String cardNumberMasked;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static BillingKey register(Long memberId, String billingKey, String cardCompany, String cardNumberMasked) {
        return new BillingKey(null, memberId, billingKey, cardCompany, cardNumberMasked, true, null, null);
    }
}
