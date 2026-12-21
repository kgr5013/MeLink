package backend.spring.melinkbackend.notice.dto;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class NoticeResponse {

    private Long schoolId;
    private String sourceUrl;

}
