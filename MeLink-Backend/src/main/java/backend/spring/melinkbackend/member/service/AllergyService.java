package backend.spring.melinkbackend.member.service;

import backend.spring.melinkbackend.common.crypto.AllergyCipher;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.member.dto.AllergyDto.*;
import backend.spring.melinkbackend.member.mapper.AllergyMapper;
import backend.spring.melinkbackend.member.mapper.ChildMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static backend.spring.melinkbackend.common.exception.ErrorCode.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AllergyService {
    private final AllergyMapper mapper;
    private final ChildMapper children;
    private final AllergyCipher cipher;

    public List<Item> items() {
        List<Item> items = mapper.items();
        if (items.size() != 19 || items.stream().anyMatch(i -> i.nameKo() == null || i.nameKo().isBlank()
                || i.nameVi() == null || i.nameVi().isBlank())) {
            log.error("알레르기 기준 목록이 올바르지 않습니다. 항목 수={}", items.size());
            throw new BusinessException(INTERNAL_ERROR, "알레르기 기준 목록을 확인해 주세요.");
        }
        return items;
    }

    private AllergyMapper.State state(long memberId, long childId) {
        var state = mapper.state(memberId, childId);
        if (state == null) throw new BusinessException(NOT_FOUND);
        return state;
    }

    public Settings read(long memberId, long childId) {
        var state = state(memberId, childId);
        boolean agreed = Boolean.TRUE.equals(state.agreed());
        return new Settings(agreed, agreed ? cipher.decrypt(memberId, state.ciphertext()) : List.of(), cipher.configured());
    }

    @Transactional
    public void save(long memberId, long childId, Selection selection) {
        if (children.lockMember(memberId) == null) throw new BusinessException(UNAUTHORIZED);
        var state = state(memberId, childId);
        var numbers = selection.numbers().stream().distinct().sorted().toList();
        if (!selection.agreed() || numbers.size() != selection.numbers().size()
                || !items().stream().map(Item::number).toList().containsAll(numbers)) {
            throw new BusinessException(INVALID_REQUEST);
        }
        String value = cipher.encrypt(memberId, numbers);
        if (state.agreed() == null) mapper.insertConsent(memberId, childId);
        else if (!state.agreed()) mapper.changeConsent(memberId, childId, true);
        mapper.save(memberId, childId, value);
        // 알레르기 번호는 민감 정보라 남기지 않는다.
        log.info("자녀 알레르기 저장 완료. memberId={}, childId={}", memberId, childId);
    }

    @Transactional
    public void revoke(long memberId, long childId) {
        if (children.lockMember(memberId) == null) throw new BusinessException(UNAUTHORIZED);
        state(memberId, childId);
        mapper.save(memberId, childId, null);
        mapper.changeConsent(memberId, childId, false);
        log.info("자녀 알레르기 동의 철회 완료. memberId={}, childId={}", memberId, childId);
    }
}
