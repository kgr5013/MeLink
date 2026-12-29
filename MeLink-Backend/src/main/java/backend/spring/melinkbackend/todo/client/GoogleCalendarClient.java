package backend.spring.melinkbackend.todo.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

// 구글 OAuth와 Google Calendar API 호출
// 키는 application-secret.properties의 google.calendar.* 에 둔다 (Git 업로드 금지).
@Component
public class GoogleCalendarClient {

    public static final String CALENDAR_SCOPE = "https://www.googleapis.com/auth/calendar.events";

    private static final String AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String USER_INFO_URL = "https://openidconnect.googleapis.com/v1/userinfo";
    private static final String EVENTS_URL = "https://www.googleapis.com/calendar/v3/calendars/primary/events";
    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() { };

    private final RestClient restClient;
    private final String clientId;
    private final String clientSecret;
    private final String redirectUri;

    public GoogleCalendarClient(
            @Value("${google.calendar.client-id:}") String clientId,
            @Value("${google.calendar.client-secret:}") String clientSecret,
            @Value("${google.calendar.redirect-uri:http://localhost:8080/calendar/google/callback}") String redirectUri) {
        // 구글이 느려도 화면이 오래 멈추지 않게 시간을 제한한다.
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.redirectUri = redirectUri;
    }

    public boolean isConfigured() {
        return !clientId.isBlank() && !clientSecret.isBlank();
    }

    // ===== 계정 연결 (OAuth) =====

    // access_type=offline, prompt=consent: 나중에 토큰을 갱신할 수 있게 refresh token을 꼭 받는다.
    public String createAuthorizationUrl(String state) {
        return UriComponentsBuilder.fromUriString(AUTH_URL)
                .queryParam("client_id", "{clientId}")
                .queryParam("redirect_uri", "{redirectUri}")
                .queryParam("response_type", "code")
                .queryParam("scope", "{scope}")
                .queryParam("access_type", "offline")
                .queryParam("prompt", "consent")
                .queryParam("state", "{state}")
                .encode()
                .buildAndExpand(clientId, redirectUri, "openid email " + CALENDAR_SCOPE, state)
                .toUriString();
    }

    public GoogleTokens requestTokens(String code) {
        MultiValueMap<String, String> form = createClientForm("authorization_code");
        form.add("code", code);
        form.add("redirect_uri", redirectUri);
        return postTokenForm(form);
    }

    public GoogleTokens refreshTokens(String refreshToken) {
        MultiValueMap<String, String> form = createClientForm("refresh_token");
        form.add("refresh_token", refreshToken);
        try {
            return postTokenForm(form);
        } catch (HttpClientErrorException.BadRequest e) {
            // invalid_grant: 회원이 권한을 취소했거나 토큰이 만료됨. 그 밖의 400은 설정 오류라 그대로 던진다.
            if (e.getResponseBodyAsString().contains("invalid_grant")) {
                throw new GoogleDisconnectedException("구글 토큰을 갱신할 수 없습니다.");
            }
            throw e;
        }
    }

    public String fetchEmail(String accessToken) {
        Map<String, Object> body = restClient.get().uri(USER_INFO_URL)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve().body(JSON);
        return body == null ? null : (String) body.get("email");
    }

    private MultiValueMap<String, String> createClientForm(String grantType) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", grantType);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        return form;
    }

    private GoogleTokens postTokenForm(MultiValueMap<String, String> form) {
        Map<String, Object> body = restClient.post().uri(TOKEN_URL)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form).retrieve().body(JSON);
        if (body == null || body.get("access_token") == null) {
            throw new RestClientException("구글 토큰 응답이 비어 있습니다.");
        }
        long expiresIn = body.get("expires_in") instanceof Number number ? number.longValue() : 0;
        return new GoogleTokens((String) body.get("access_token"), (String) body.get("refresh_token"),
                LocalDateTime.now().plusSeconds(expiresIn), (String) body.get("scope"));
    }

    // ===== 일정 =====

    // 만든 일정의 구글 ID를 돌려준다.
    public String createEvent(String accessToken, String title, String description, LocalDate date) {
        try {
            Map<String, Object> body = restClient.post().uri(EVENTS_URL)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(createEventBody(title, description, date))
                    .retrieve().body(JSON);
            if (body == null || body.get("id") == null) {
                throw new RestClientException("구글 일정 응답이 비어 있습니다.");
            }
            return (String) body.get("id");
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new GoogleDisconnectedException("구글 인증이 거부되었습니다.");
        }
    }

    // 구글에 그 일정이 없으면 false
    public boolean updateEvent(String accessToken, String googleEventId, String title, String description, LocalDate date) {
        try {
            restClient.patch().uri(EVENTS_URL + "/{id}", googleEventId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(createEventBody(title, description, date))
                    .retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException e) {
            return handleMissing(e);
        }
    }

    // 이미 구글에서 지운 일정이면 그대로 넘어간다.
    public void deleteEvent(String accessToken, String googleEventId) {
        try {
            restClient.delete().uri(EVENTS_URL + "/{id}", googleEventId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException e) {
            handleMissing(e);
        }
    }

    private boolean handleMissing(HttpClientErrorException e) {
        if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
            throw new GoogleDisconnectedException("구글 인증이 거부되었습니다.");
        }
        if (e.getStatusCode() == HttpStatus.NOT_FOUND || e.getStatusCode() == HttpStatus.GONE) {
            return false;
        }
        throw e;
    }

    // 마감일 하루짜리 종일 일정. 구글의 end.date는 끝나는 날의 다음 날이다.
    private Map<String, Object> createEventBody(String title, String description, LocalDate date) {
        Map<String, Object> body = new HashMap<>();
        body.put("summary", title);
        body.put("description", description == null ? "" : description);
        body.put("start", Map.of("date", date.toString()));
        body.put("end", Map.of("date", date.plusDays(1).toString()));
        body.put("status", "confirmed");
        return body;
    }
}
