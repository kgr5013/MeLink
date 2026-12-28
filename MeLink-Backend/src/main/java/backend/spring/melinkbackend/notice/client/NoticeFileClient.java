package backend.spring.melinkbackend.notice.client;

import backend.spring.melinkbackend.notice.dto.NoticePage;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

// 학교 홈페이지에서 첨부파일과 상세 페이지 본문을 가져온다.
@Component
public class NoticeFileClient {

    // Gemini가 직접 읽을 수 있는 형식
    private static final Map<String, MediaType> SUPPORTED_TYPES = Map.of(
            "jpg", MediaType.IMAGE_JPEG,
            "jpeg", MediaType.IMAGE_JPEG,
            "png", MediaType.IMAGE_PNG,
            "webp", MediaType.parseMediaType("image/webp"),
            "pdf", MediaType.APPLICATION_PDF);

    // 서버에서 글자를 꺼내야 하는 형식
    private static final Set<String> HWP_EXTENSIONS = Set.of("hwp", "hwpx");

    private static final String BODY_SELECTOR = ".bbsV_cont";

    private final RestClient restClient;

    public NoticeFileClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public boolean isSupported(String url) {
        return SUPPORTED_TYPES.containsKey(extension(url));
    }

    public boolean isPdf(String url) {
        return "pdf".equals(extension(url));
    }

    public boolean isHwp(String url) {
        return HWP_EXTENSIONS.contains(extension(url));
    }

    public NoticeFile download(String url) {
        MediaType type = SUPPORTED_TYPES.get(extension(url));
        if (type == null) {
            throw new IllegalArgumentException("지원하지 않는 파일 형식입니다: " + url);
        }
        return new NoticeFile(downloadBytes(url), type);
    }

    public byte[] downloadBytes(String url) {
        byte[] data = restClient.get().uri(URI.create(url)).retrieve().body(byte[].class);
        if (data == null || data.length == 0) {
            throw new IllegalStateException("가정통신문 파일이 비어 있습니다: " + url);
        }
        return data;
    }

    public NoticePage fetchPage(String detailUrl) {
        String html = restClient.get().uri(URI.create(detailUrl)).retrieve().body(String.class);
        return parsePage(html == null ? "" : html, detailUrl);
    }

    NoticePage parsePage(String html, String detailUrl) {
        Document document = Jsoup.parse(html, detailUrl);
        Element body = document.selectFirst(BODY_SELECTOR);
        if (body == null) {
            throw new IllegalStateException("상세 페이지에서 본문을 찾지 못했습니다: " + detailUrl);
        }
        List<String> imageUrls = body.select("img[src]").stream()
                .map(image -> image.absUrl("src"))
                .filter(this::isSupported)
                .distinct()
                .toList();

        // 문단과 줄바꿈을 살려서 글자만 꺼낸다.
        body.select("br").after("\n");
        body.select("p, div, li, tr").append("\n");
        return new NoticePage(body.wholeText().strip(), imageUrls);
    }

    private String extension(String url) {
        if (url == null || !url.startsWith("http")) {
            return "";
        }
        String path = url.split("[?#]", 2)[0];
        String extension = StringUtils.getFilenameExtension(path);
        return extension == null ? "" : extension.toLowerCase(Locale.ROOT);
    }

    public record NoticeFile(byte[] data, MediaType type) {
    }
}
