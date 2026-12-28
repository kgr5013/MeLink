package backend.spring.melinkbackend.notice.dto;

import java.util.List;

// 오늘시간표 /v1/notices 응답. 글 작성자 이름(writer)은 개인정보라 받지 않는다.
public record NoticeResponse(List<Item> notices) {

    public record Item(
            String title,
            String date,
            String detailUrl,
            String boardName,
            String nttSn,
            List<Attachment> files
    ) {
    }

    public record Attachment(String name, String url) {
    }
}
