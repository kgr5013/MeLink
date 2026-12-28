package backend.spring.melinkbackend.notice.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.spring.melinkbackend.notice.client.OnulTimeClient;
import backend.spring.melinkbackend.notice.domain.Schools;
import backend.spring.melinkbackend.notice.dto.NoticeResponse;
import backend.spring.melinkbackend.notice.mapper.NoticeMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NoticesServiceImplTest {

    private final NoticeMapper mapper = mock(NoticeMapper.class);
    private final OnulTimeClient client = mock(OnulTimeClient.class);
    private final NoticeOcrService ocr = mock(NoticeOcrService.class);
    private final PersonalInfoMasker masker = mock(PersonalInfoMasker.class);
    private final NoticesServiceImpl service = new NoticesServiceImpl(mapper, client, ocr, masker);

    @BeforeEach
    void setUp() {
        Schools school = new Schools();
        school.setSchoolId(1L);
        school.setSchoolCode("S1");
        school.setOfficeCode("O1");
        school.setSchoolName("테스트초");
        school.setFirstFollowedAt(LocalDateTime.of(2026, 12, 10, 15, 30));
        when(mapper.findFollowedSchools()).thenReturn(List.of(school));
        when(ocr.extract(any())).thenReturn(Optional.of("본문"));
        when(masker.mask(anyString())).thenAnswer(call -> call.getArgument(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026.12.10", "2026.12.11"})
    void 팔로우한_날부터_올라온_글은_저장한다(String date) {
        givenNotice(date);

        service.fetchNotices();

        verify(mapper).postNotice(argThat(notice -> "S1-100".equals(notice.getExternalId())));
    }

    @Test
    void 팔로우_이전_글은_추출도_저장도_하지_않는다() {
        givenNotice("2026.12.09");

        service.fetchNotices();

        verifyNotSaved();
    }

    @Test
    void 게시일이_없는_글은_저장하지_않는다() {
        givenNotice(null);

        service.fetchNotices();

        verifyNotSaved();
    }

    @Test
    void 이미_저장한_글은_다시_처리하지_않는다() {
        givenNotice("2026.12.11");
        when(mapper.existsByExternalId("S1-100")).thenReturn(true);

        service.fetchNotices();

        verifyNotSaved();
    }

    private void givenNotice(String date) {
        when(client.fetchNotice("O1", "S1")).thenReturn(new NoticeResponse(List.of(
                new NoticeResponse.Item("제목", date, "https://example.com", "가정통신문", "100", List.of()))));
    }

    private void verifyNotSaved() {
        verify(ocr, never()).extract(any());
        verify(mapper, never()).postNotice(any());
    }
}
