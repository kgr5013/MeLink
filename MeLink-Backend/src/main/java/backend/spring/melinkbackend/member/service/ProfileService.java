package backend.spring.melinkbackend.member.service;

import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.member.dto.ProfileDto.*;
import backend.spring.melinkbackend.member.entity.Member;
import backend.spring.melinkbackend.member.mapper.ProfileMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static backend.spring.melinkbackend.common.exception.ErrorCode.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProfileService {
    private final ProfileMapper mapper;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public Profile profile(long id) {
        Account account = mapper.account(id);
        if (account == null) throw new BusinessException(UNAUTHORIZED);
        Set<String> columns = mapper.columns();
        List<School> schools = columns.contains("school_follows.member_id") && columns.contains("schools.school_id")
                ? mapper.schools(id) : List.of();
        return new Profile(account, schools, plan(id, columns));
    }

    public boolean premium(long id) {
        return plan(id, mapper.columns()).premium();
    }

    private Plan plan(long id, Set<String> columns) {
        Plan paid = columns.contains("subscriptions.member_id")
                ? mapper.plan(id, columns.contains("subscriptions.plan_type")) : null;
        return paid == null ? new Plan(false, null, null) : paid;
    }

    private Member lock(long id) {
        Member member = mapper.lock(id);
        if (member == null) throw new BusinessException(UNAUTHORIZED);
        return member;
    }

    @Transactional
    public Account update(long id, Changes changes) {
        lock(id);
        String name = changes.nickname().strip();
        if (mapper.duplicate(id, name)) throw new BusinessException(DUPLICATED);
        try {
            mapper.update(id, name, changes.notifications());
        } catch (DuplicateKeyException duplicate) {
            throw new BusinessException(DUPLICATED);
        }
        log.info("프로필 수정 완료. memberId={}", id);
        return mapper.account(id);
    }

    @Transactional
    public void withdraw(long id, Withdrawal request) {
        Member member = lock(id);
        if (!request.confirmed() || request.password().getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(request.password(), member.getPasswordHash())) {
            log.warn("회원 탈퇴 확인 실패. memberId={}", id);
            throw new BusinessException(INVALID_REQUEST, "비밀번호를 확인해 주세요.");
        }
        Set<String> columns = mapper.columns();
        if (columns.contains("subscriptions.member_id")) mapper.cancel(id, columns);
        if (columns.contains("billing_keys.member_id")) mapper.disableBilling(id);
        if (columns.contains("notifications.member_id")) mapper.deleteNotifications(id);
        if (columns.contains("calendar_events.member_id")) mapper.deleteCalendarEvents(id);
        if (columns.contains("calendar_integrations.member_id")) mapper.deleteCalendarIntegration(id);
        if (columns.contains("tasks.member_id")) mapper.deleteTasks(id);
        if (columns.contains("child_allergies.child_id")) mapper.deleteAllergies(id);
        if (columns.contains("children.member_id")) mapper.deleteChildren(id);
        if (columns.contains("school_follows.member_id")) mapper.deleteFollows(id);
        mapper.deleteVerifications(member.getEmail());
        mapper.deleteConsents(id);
        tokens.revokeAll(id);
        // 게시글·결제 이력의 외래키를 유지하고 계정 식별 정보는 제거한다.
        // 길이가 제한된 닉네임에도 들어가는 무작위 탈퇴 식별자
        String alias = "w" + UUID.randomUUID().toString().replace("-", "").substring(0, 19);
        if (mapper.anonymize(id, alias) != 1) throw new BusinessException(UNAUTHORIZED);
        log.info("회원 탈퇴 완료. memberId={}", id);
    }
}
