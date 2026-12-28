package backend.spring.melinkbackend.payment.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PaymentMethod {

    private Long paymentMethodId;
    private Long memberId;
    private String customerKey;
    private String billingKey;
    private String cardCompany;
    private String cardNumberMasked;
    private boolean active;
    private LocalDateTime createdAt;

    public static PaymentMethod register(Long memberId, String customerKey, String billingKey,
                                          String cardCompany, String cardNumberMasked) {
        return new PaymentMethod(null, memberId, customerKey, billingKey, cardCompany, cardNumberMasked, true, null);
    }
}
