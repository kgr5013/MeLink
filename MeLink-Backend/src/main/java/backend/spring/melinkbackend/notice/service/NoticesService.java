package backend.spring.melinkbackend.notice.service;

import backend.spring.melinkbackend.notice.domain.Notices;
import backend.spring.melinkbackend.notice.domain.Schools;

import java.util.List;

public interface NoticesService {

    public List<Schools> findAllSchools();

    public void fetchNotices();

}
