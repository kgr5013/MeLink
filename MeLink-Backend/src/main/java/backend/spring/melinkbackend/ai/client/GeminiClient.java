package backend.spring.melinkbackend.ai.client;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;
import org.springframework.stereotype.Component;

import java.util.List;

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
