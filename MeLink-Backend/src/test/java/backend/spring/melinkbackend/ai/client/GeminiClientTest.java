package backend.spring.melinkbackend.ai.client;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class GeminiClientTest {

    @Autowired
    private GeminiClient geminiClient;

    @Test
    @DisplayName("TEST-LETTER-041 Gemini에 질문하면 답이 온다")
    void askAndAnswer() {
        String answer = geminiClient.ask("안녕이라는 말을 베트남어로 한 단어만 알려줘");

        System.out.println(answer);
        assertThat(answer).isNotBlank();
    }
}