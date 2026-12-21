package backend.spring.melinkbackend.notice.dto;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Getter @Setter
@ToString

public class NoticeSchoolResponse {

    private Long school_id;
    private String school_code;
    private String office_code;
    private String school_name;


    public NoticeSchoolResponse(String school_code, String office_code) {
        this(null, school_code, office_code, null);

    }

}
