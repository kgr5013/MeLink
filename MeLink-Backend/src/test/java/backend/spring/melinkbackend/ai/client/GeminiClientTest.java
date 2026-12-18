package backend.spring.melinkbackend.ai.client;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class GeminiClientTest {

    @Autowired
    private GeminiClient geminiClient;

    @Test
    void askAndAnswer() {
        String answer = geminiClient.ask("안녕이라는 말을 베트남어로 한 단어만 알려줘");

        System.out.println(answer);
        assertThat(answer).isNotBlank();
    }
}