package backend.spring.melinkbackend.todo.client;

// 구글 연결이 끊겨서 회원이 다시 연결해야 하는 상태
public class GoogleDisconnectedException extends RuntimeException {

    public GoogleDisconnectedException(String message) {
        super(message);
    }
}
