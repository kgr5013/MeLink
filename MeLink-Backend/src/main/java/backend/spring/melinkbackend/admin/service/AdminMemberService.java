package backend.spring.melinkbackend.admin.service;

import backend.spring.melinkbackend.admin.dto.AdminMemberDto.Detail;
import backend.spring.melinkbackend.admin.dto.AdminMemberDto.Page;
import backend.spring.melinkbackend.admin.dto.AdminMemberDto.StatusRequest;
import backend.spring.melinkbackend.admin.mapper.AdminMemberMapper;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.member.service.TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminMemberService {
    private static final int PAGE_SIZE = 10;
    private static final int MAX_KEYWORD_LENGTH = 255;
    private final AdminMemberMapper mapper;
    private final TokenService tokens;

    @Transactional(readOnly = true)
    public Page search(String keyword, boolean suspended, int page) {
        if (keyword.length() > MAX_KEYWORD_LENGTH || page < 0 || page > Integer.MAX_VALUE / PAGE_SIZE) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        String term = keyword.strip();
        boolean subscriptions = mapper.relatedTables().contains("subscriptions");
        var rows = mapper.search(term, suspended, page * PAGE_SIZE, PAGE_SIZE, subscriptions);
        return new Page(rows, mapper.count(term, suspended), page, PAGE_SIZE);
    }

    @Transactional(readOnly = true)
    public Detail detail(long id) {
        var tables = mapper.relatedTables();
        var member = mapper.find(id, tables.contains("subscriptions"));
        if (member == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        boolean schools = tables.contains("schools");
        return new Detail(member,
                schools && tables.contains("school_follows") ? mapper.followedSchools(id) : null,
                schools && tables.contains("children") ? mapper.childSchools(id) : null,
                "SUSPENDED".equals(member.status()) ? mapper.currentReason(id) : null);
    }

    @Transactional
    public void changeStatus(long id, long adminId, StatusRequest request) {
        if (id == adminId) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "본인 계정은 변경할 수 없습니다.");
        }
        String current = mapper.lockStatus(id);
        if (current == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        boolean suspend = request.suspended();
        if (!(suspend ? "ACTIVE" : "SUSPENDED").equals(current)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "회원 상태가 변경되었습니다. 다시 조회하세요.");
        }
        if (suspend) {
            if (request.reason() == null || request.reason().isBlank()) {
                throw new BusinessException(ErrorCode.INVALID_REQUEST, "정지 사유를 입력하세요.");
            }
            mapper.suspend(id, adminId, request.reason().strip());
            tokens.revokeAll(id);
        } else {
            mapper.release(id, adminId);
        }
        mapper.changeStatus(id, suspend ? "SUSPENDED" : "ACTIVE");
        log.info("관리자 회원 상태 변경. adminId={}, memberId={}, status={}", adminId, id, suspend ? "SUSPENDED" : "ACTIVE");
    }
}
