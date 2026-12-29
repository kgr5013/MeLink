package backend.spring.melinkbackend.payment.exception;

import lombok.Getter;


@Getter
public class TossApiException extends RuntimeException {
    private final String tossCode;

    public TossApiException(String tossCode, String message) {
        super(message);
        this.tossCode = tossCode;
    }
}
