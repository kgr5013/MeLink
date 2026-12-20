package backend.spring.melinkbackend.notice.service;

import backend.spring.melinkbackend.notice.client.OnulTimeClient;
import backend.spring.melinkbackend.notice.domain.Notices;
import backend.spring.melinkbackend.notice.domain.Schools;
import backend.spring.melinkbackend.notice.dto.NoticeResponse;
import backend.spring.melinkbackend.notice.mapper.GetMapper;
import backend.spring.melinkbackend.notice.mapper.PostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticesServiceImpl implements NoticesService {

    private final GetMapper getMapper;
    private final PostMapper postMapper;
    private final OnulTimeClient onulTimeClient;

    @Override
    public List<Schools> findAllSchools() {

        return getMapper.findAllSchools();

    }

    @Override
    public void fetchNotices() {

        List<Schools> schools = findAllSchools();
        List<Notices> notices = new ArrayList<>();
        for (Schools school : schools) {
            try {
                // DB에 저장된 각각의 학교 데이터를 가져와 오늘시간표 OPEN API 로 각 학교의 가정통신문을 조회한다.
                NoticeResponse response = onulTimeClient.fetchNotice(
                        school.getOfficeCode(),
                        school.getSchoolCode());
                // 만약 학교에 조회된 가정통신문에 없으면 다음 학교로 진행
                if (response == null) {
                    continue;
                }

                // 만일 동일한 url를 가져왔을 경우 다음 학교로 진행
//                if(response.getSourceUrl().equals(school.getSourceUrl()) ){
//                    continue;
//                }

                postMapper.postNotice(response.getSourceUrl(), school.getSchoolId());

            } catch (Exception e) {
                throw new RuntimeException("가정통신문 조회를 실패했습니다.", e);
            }

        }
    }
}
