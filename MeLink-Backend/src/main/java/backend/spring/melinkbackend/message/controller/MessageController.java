package backend.spring.melinkbackend.message.controller;

import backend.spring.melinkbackend.common.response.ApiResponse;
import backend.spring.melinkbackend.message.dto.MessageConversationResponse;
import backend.spring.melinkbackend.message.dto.MessageDetailResponse;
import backend.spring.melinkbackend.message.dto.MessageSendRequest;
import backend.spring.melinkbackend.message.dto.MessageUnreadResponse;
import backend.spring.melinkbackend.message.service.MessageService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// 쪽지 API (회원 전용)
@RestController
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @PostMapping("/api/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Long> sendMessage(
            @Valid @RequestBody MessageSendRequest request,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("쪽지를 보냈습니다.", messageService.sendMessage(memberId, request));
    }

    @GetMapping("/api/messages/unread-count")
    public ApiResponse<MessageUnreadResponse> countUnread(
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("안 읽은 쪽지 개수 조회 성공", messageService.countUnread(memberId));
    }

    // 쪽지함 목록: 상대 회원별로 한 줄씩, 최근 쪽지 순
    @GetMapping("/api/messages/conversations")
    public ApiResponse<List<MessageConversationResponse>> findConversations(
            @RequestParam(defaultValue = "0") int page,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("쪽지함 조회 성공", messageService.findConversations(memberId, page));
    }

    @GetMapping("/api/messages/conversations/{partnerId}")
    public ApiResponse<MessageDetailResponse> findConversation(
            @PathVariable Long partnerId,
            @RequestParam(required = false) Long beforeId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("쪽지 조회 성공", messageService.findConversation(memberId, partnerId, beforeId));
    }

    @PatchMapping("/api/messages/conversations/{partnerId}/read")
    public ApiResponse<MessageUnreadResponse> readConversation(
            @PathVariable Long partnerId,
            @RequestParam Long lastMessageId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("쪽지를 읽음 처리했습니다.",
                messageService.readConversation(memberId, partnerId, lastMessageId));
    }

    @DeleteMapping("/api/messages/conversations/{partnerId}")
    public ApiResponse<MessageUnreadResponse> deleteConversation(
            @PathVariable Long partnerId,
            @RequestParam Long lastMessageId,
            @AuthenticationPrincipal(expression = "memberId") Long memberId) {
        return ApiResponse.success("쪽지를 삭제했습니다.",
                messageService.deleteConversation(memberId, partnerId, lastMessageId));
    }
}