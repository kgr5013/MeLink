package backend.spring.melinkbackend.notice.service;

import backend.spring.melinkbackend.notice.domain.Schools;

import java.util.List;

public interface NoticesService {

    /** 한 명 이상이 팔로우한 학교 목록 */
    List<Schools> findFollowedSchools();

    /** 팔로우한 학교의 새 가정통신문을 가져와 저장한다. */
    void fetchNotices();

}
