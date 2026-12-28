package backend.spring.melinkbackend.member.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.member.dto.AllergyDto.*;
import backend.spring.melinkbackend.member.service.AllergyService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members/me")
@RequiredArgsConstructor
public class AllergyController {
    private final AllergyService service;

    @GetMapping("/allergy-items")
    public ApiResponse<List<Item>> items() {
        return ApiResponse.success("알레르기 기준 목록", service.items());
    }

    @GetMapping("/children/{childId}/allergies")
    public ApiResponse<Settings> read(@AuthenticationPrincipal(expression = "memberId") Long memberId,
                                      @PathVariable long childId) {
        return ApiResponse.success("알레르기 조회", service.read(memberId, childId));
    }

    @PatchMapping("/children/{childId}/allergies")
    public ApiResponse<Void> save(@AuthenticationPrincipal(expression = "memberId") Long memberId,
                                   @PathVariable long childId, @Valid @RequestBody Selection selection) {
        service.save(memberId, childId, selection);
        return ApiResponse.success("알레르기 저장", null);
    }

    @DeleteMapping("/children/{childId}/allergies")
    public ApiResponse<Void> revoke(@AuthenticationPrincipal(expression = "memberId") Long memberId,
                                     @PathVariable long childId) {
        service.revoke(memberId, childId);
        return ApiResponse.success("알레르기 정보 삭제 및 동의 철회", null);
    }
}
