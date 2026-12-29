package backend.spring.melinkbackend.payment.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED = "FAILED";

    public static final String TYPE_SUBSCRIBE = "SUBSCRIBE";
    public static final String TYPE_RECURRING = "RECURRING";

    private Long paymentId;
    private Long memberId;
    private Long planId;
    private Long subscriptionId;
    private Long paymentMethodId;
    private String paymentKey;
    private String orderId;
    private int amount;
    private String status;
    private String paymentType;
    private LocalDateTime requestedAt;
    private LocalDateTime approvedAt;
    private LocalDateTime canceledAt;
    private String failureReason;

    public static Payment ready(Long memberId, Long planId, Long subscriptionId, Long paymentMethodId,
                                 String orderId, int amount, String paymentType) {
        return new Payment(null, memberId, planId, subscriptionId, paymentMethodId, null, orderId, amount,
                STATUS_PENDING, paymentType, null, null, null, null);
    }
}
