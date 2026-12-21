package backend.spring.melinkbackend.admin.controller;

import backend.spring.melinkbackend.admin.dto.AdminMemberDto.Detail;
import backend.spring.melinkbackend.admin.dto.AdminMemberDto.Page;
import backend.spring.melinkbackend.admin.dto.AdminMemberDto.StatusRequest;
import backend.spring.melinkbackend.admin.service.AdminMemberService;
import backend.spring.melinkbackend.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminMemberController {
    private final AdminMemberService service;

    @GetMapping
    public ApiResponse<Page> list(@RequestParam(defaultValue = "") String keyword,
                                  @RequestParam(defaultValue = "false") boolean suspended,
                                  @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success("회원 목록 조회", service.search(keyword, suspended, page));
    }

    @GetMapping("/{id}")
    public ApiResponse<Detail> detail(@PathVariable long id) {
        return ApiResponse.success("회원 상세 조회", service.detail(id));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Void> changeStatus(@PathVariable long id,
                                          @AuthenticationPrincipal(expression = "memberId") Long adminId,
                                          @Valid @RequestBody StatusRequest request) {
        service.changeStatus(id, adminId, request);
        return ApiResponse.success("회원 상태를 변경했습니다.", null);
    }
}
