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

    private Long paymentId;
    private Long subscriptionId;
    private String paymentKey;
    private String orderId;
    private int amount;
    private String status;
    private LocalDateTime approvedAt;
    private String failReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static Payment ready(Long subscriptionId, String orderId, int amount) {
        return new Payment(null, subscriptionId, null, orderId, amount, STATUS_PENDING, null, null, null, null);
    }
}
