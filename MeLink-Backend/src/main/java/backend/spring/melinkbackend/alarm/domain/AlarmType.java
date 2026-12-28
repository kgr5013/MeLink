package backend.spring.melinkbackend.alarm.domain;

// 알림 유형 (notifications.notification_type 값)
public final class AlarmType {

    public static final String LETTER = "LETTER";       // 새 가정통신문
    public static final String DEADLINE = "DEADLINE";   // 마감 D-1·D-3
    public static final String MEAL = "MEAL";           // 알레르기 급식 전날
    public static final String COMMENT = "COMMENT";     // 댓글 답글
    public static final String MESSAGE = "MESSAGE";     // 쪽지
    public static final String PAYMENT = "PAYMENT";     // 구독·결제

    private static final String[] ALL = {LETTER, DEADLINE, MEAL, COMMENT, MESSAGE, PAYMENT};

    private AlarmType() {
    }

    public static boolean isValid(String type) {
        if (type == null) {
            return false;
        }
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i].equals(type)) {
                return true;
            }
        }
        return false;
    }
}