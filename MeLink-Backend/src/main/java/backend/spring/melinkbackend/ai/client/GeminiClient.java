package backend.spring.melinkbackend.ai.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;
import org.springframework.stereotype.Component;

import java.util.List;
import tools.jackson.core.JacksonException;

@Slf4j
@Component

public class GeminiClient {
    private final ChatClient chatClient;

    public GeminiClient(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public String ask(String prompt) {
        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }

    public <T> T ask(String systemPrompt, String userPrompt, Class<T> responseType) {
        try {
            return callForObject(systemPrompt, userPrompt, responseType);
        } catch (JacksonException e) {
            // AI 답이 중간에 끊기면 형식이 깨진다. 한 번만 다시 부른다.
            log.warn("AI 답을 읽지 못해 다시 요청합니다: {}", e.getOriginalMessage());
            return callForObject(systemPrompt, userPrompt, responseType);
        }
    }

    private <T> T callForObject(String systemPrompt, String userPrompt, Class<T> responseType) {
        return chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .entity(responseType);
    }

    // 이미지·PDF를 함께 보낸다.
    public <T> T askWithMedia(String systemPrompt, String userPrompt, List<Media> media, Class<T> responseType) {
        return chatClient.prompt()
                .system(systemPrompt)
                .user(user -> user
                        .text(userPrompt)
                        .media(media.toArray(Media[]::new)))
                .call()
                .entity(responseType);
    }
}
