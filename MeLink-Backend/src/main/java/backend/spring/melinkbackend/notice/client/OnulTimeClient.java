package backend.spring.melinkbackend.notice.client;

import backend.spring.melinkbackend.notice.dto.NoticeResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class OnulTimeClient {

    // 해당 오늘시간표 api 키값을 properties에서 가져오게 하기
//    private final apiKey = @Value("${.key}") String apiKey;

    private final RestClient restClient =
            RestClient.builder()
                    .baseUrl("https://api.onultime.com")
                    .defaultHeader("X-API-Key", "5e24af746011257b233ce22e6c46ea010c66302f7e419884")
                    .build();

    //리턴형을 dto로 해서 json을 받는다.
    public NoticeResponse fetchNotice(String officeCode, String schoolCode) {
        // office 코드와 school 코드를 받아서 오늘시간표 외부 api로 전달한다.
        // 그럼 해당 학교의 가정통신문 이미지 url이 json으로 리턴된다.
        return restClient.get()
                .uri(uri -> uri.path("/v1/notices")
                        .queryParam("officeCode", officeCode)
                        .queryParam("schoolCode", schoolCode)
                        .queryParam("page", 1)
                        .build())
                .retrieve()
                .body(NoticeResponse.class);
    }

}
