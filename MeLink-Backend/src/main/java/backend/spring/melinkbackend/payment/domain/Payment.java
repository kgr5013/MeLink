package backend.spring.melinkbackend.payment.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

// payments 테이블과 1:1
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED = "FAILED";

    private Long paymentId;
    private Long subscriptionId;
    private String paymentKey;    // 토스 승인 성공 후 채워짐
    private String orderId;
    private int amount;
    private String status;        // PENDING, SUCCESS, FAILED
    private LocalDateTime approvedAt;
    private String failReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 결제 요청 직후, 승인 전 상태로 저장할 결제 1건 (ID·일시는 DB가 채움)
    public static Payment ready(Long subscriptionId, String orderId, int amount) {
        return new Payment(null, subscriptionId, null, orderId, amount, STATUS_PENDING, null, null, null, null);
    }
}
