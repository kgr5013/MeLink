package backend.spring.melinkbackend.notice.service;

import backend.spring.melinkbackend.notice.dto.SchoolResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class NoticesServiceImpl implements NoticesService{

    private final RestClient restClien = RestClient.builder()
            .baseUrl("https://api.onultime.com")
            .build();

    public SchoolResponse searchSchool(String schoolName) {
        return restClien.get()
                .uri(uri -> uri.path("/v1/support/search")
                        .queryParam("query","{schoolName}")
                        .build(schoolName))
                .retrieve()
                .body(SchoolResponse.class);
    }

}
