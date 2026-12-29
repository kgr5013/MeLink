package backend.spring.melinkbackend.member.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.member.dto.ChildRequest;
import backend.spring.melinkbackend.member.service.ChildService;
import backend.spring.melinkbackend.member.service.ChildService.Family;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members/me/children")
@RequiredArgsConstructor
public class ChildController {
    private final ChildService children;

    @GetMapping
    public ApiResponse<Family> list(@AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("자녀 조회 성공", children.findAll(memberId));
    }

    @PostMapping
    public ApiResponse<Family> register(@AuthenticationPrincipal(expression = "memberId") Long memberId,
                                        @Valid @RequestBody ChildRequest input) {
        return ApiResponse.success("자녀 등록 성공", children.save(memberId, null, input));
    }

    @PatchMapping("/{childId}")
    public ApiResponse<Family> update(@AuthenticationPrincipal(expression = "memberId") Long memberId,
                                      @PathVariable long childId, @Valid @RequestBody ChildRequest input) {
        return ApiResponse.success("자녀 수정 성공", children.save(memberId, childId, input));
    }
}
