package backend.spring.melinkbackend.notice.domain;


import lombok.*;

import java.time.LocalDateTime;

@Getter@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class Notices {

    private Long noticeId;
    private String externalId;
    private Long schoolId;
    private Long uploaderId;
    private String noticeType;
    private String title;
    private String category;
    private LocalDateTime dueDate;
    private boolean isReplyRequired;
    private String sourceType;
    private String sourceUrl;
    private String originalText;
    private String ocrText;
    private boolean isPersonalInfoRemoved;
    private String visibility;
    private String processingStatus;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}
