package backend.spring.melinkbackend.notice.service;

import backend.spring.melinkbackend.notice.client.OnulTimeClient;
import backend.spring.melinkbackend.notice.domain.Notices;
import backend.spring.melinkbackend.notice.domain.Schools;
import backend.spring.melinkbackend.notice.dto.NoticeResponse;
import backend.spring.melinkbackend.notice.mapper.GetMapper;
import backend.spring.melinkbackend.notice.mapper.PostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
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

    // 매주 월~금 오후 8시에 db에 저장되어 있는 각 학교 가정통신문 업데이트
    @Scheduled(cron = "0 0 20 * * MON-FRI", zone = "Asia/Seoul")
    @Override
    public void fetchNotices() {

        List<Schools> schools = findAllSchools();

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
                if(response.getSourceUrl().equals(getMapper.findSourceUrl(school.getSchoolId()))){
                    continue;
                }

                // ai를 활용하여 url로 가져온 이미지에서 title, original_text을 추출하고, 가정통신문에 개인 정보가 있으면 가림을 하는 로직을 구현한다.
                // 구현해야 될 곳.

                // 이미지 url로 가져오는 학교의 가정통신문을 notices 테이블에 저장
                postMapper.postNotice(response.getSourceUrl(), school.getSchoolId());

            } catch (Exception e) {
                IO.println(school.getSchoolName() + " 초등학교의 가정통신문 조회를 실패했습니다. \n" + e);
            }

        }
    }
}
