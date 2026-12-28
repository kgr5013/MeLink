package backend.spring.melinkbackend.notice.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 사진으로 올리는 문서 종류. 종류에 따라 공개 범위가 정해진다.
@Getter
@RequiredArgsConstructor
public enum UploadNoticeType {

    LETTER("SCHOOL", "가정통신문"),   // 같은 학교 팔로워에게 공유
    DIARY("PRIVATE", "알림장");       // 올린 본인만

    private final String visibility;
    private final String label;
}
