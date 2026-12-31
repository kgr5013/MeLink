package backend.spring.melinkbackend.message.service;

import backend.spring.melinkbackend.alarm.service.AlarmNotifyService;
import backend.spring.melinkbackend.common.exception.BusinessException;
import backend.spring.melinkbackend.common.exception.ErrorCode;
import backend.spring.melinkbackend.message.domain.Message;
import backend.spring.melinkbackend.message.dto.MessageConversationResponse;
import backend.spring.melinkbackend.message.dto.MessageDetailResponse;
import backend.spring.melinkbackend.message.dto.MessageItemResponse;
import backend.spring.melinkbackend.message.dto.MessageSendRequest;
import backend.spring.melinkbackend.message.dto.MessageUnreadResponse;
import backend.spring.melinkbackend.message.mapper.MessageMapper;
import backend.spring.melinkbackend.school.service.SchoolFollowService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 같은 학교 학부모 간 1:1 쪽지 (FUNC-MESSAGE-001 ~ 009, REQ-MSG-001 ~ 003)
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageService {

    private static final int CONVERSATION_PAGE_SIZE = 20;
    private static final int MESSAGE_PAGE_SIZE = 30;

    private final MessageMapper messageMapper;
    private final SchoolFollowService schoolFollowService;
    private final AlarmNotifyService alarmNotifyService;

    // 무료·유료 회원 모두 보낼 수 있다. 두 사람이 같은 학교를 팔로우할 때만 저장한다.
    @Transactional
    public Long sendMessage(Long memberId, MessageSendRequest request) {
        if (memberId.equals(request.receiverId())) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "나에게는 쪽지를 보낼 수 없습니다.");
        }
        if (!messageMapper.existsActiveMember(request.receiverId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "탈퇴했거나 이용할 수 없는 회원이라 쪽지를 보낼 수 없습니다.");
        }
        if (!schoolFollowService.isFollowing(memberId, request.schoolId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "팔로우한 학교의 학부모에게만 쪽지를 보낼 수 있습니다.");
        }
        if (!schoolFollowService.isFollowing(request.receiverId(), request.schoolId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "상대가 이 학교를 더 이상 팔로우하지 않아 쪽지를 보낼 수 없습니다.");
        }
        String content = request.content().trim();
        Message message = new Message(request.schoolId(), memberId, request.receiverId(), content);
        messageMapper.saveMessage(message);
        log.info("쪽지 전송. messageId={}, senderId={}, receiverId={}", message.getMessageId(), memberId, request.receiverId());
        // 받는 사람에게 쪽지 알림 (FUNC-ALARM-018, 커밋 후 생성)
        alarmNotifyService.notifyMessage(message.getMessageId(), memberId, request.receiverId(), content);
        return message.getMessageId();
    }

    @Transactional(readOnly = true)
    public List<MessageConversationResponse> findConversations(Long memberId, int page) {
        int offset = Math.max(page, 0) * CONVERSATION_PAGE_SIZE;
        return messageMapper.findAllConversations(memberId, CONVERSATION_PAGE_SIZE, offset);
    }

    @Transactional(readOnly = true)
    public MessageDetailResponse findConversation(Long memberId, Long partnerId, Long beforeId) {
        MessageConversationResponse conversation = messageMapper.findConversation(memberId, partnerId);
        if (conversation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "주고받은 쪽지가 없습니다.");
        }
        // 한 개 더 가져와서 예전 쪽지가 남았는지 확인한다.
        List<MessageItemResponse> messages =
                messageMapper.findMessages(memberId, partnerId, beforeId, MESSAGE_PAGE_SIZE + 1);
        boolean hasMore = messages.size() > MESSAGE_PAGE_SIZE;
        if (hasMore) {
            messages = messages.subList(0, MESSAGE_PAGE_SIZE);
        }
        return new MessageDetailResponse(conversation, messages.reversed(), hasMore);
    }

    @Transactional(readOnly = true)
    public MessageUnreadResponse countUnread(Long memberId) {
        return new MessageUnreadResponse(messageMapper.countUnread(memberId));
    }

    // 화면에 보인 쪽지(lastMessageId)까지만 처리해서, 그 사이 새로 온 쪽지가 읽음이 되지 않게 한다.
    @Transactional
    public MessageUnreadResponse readConversation(Long memberId, Long partnerId, Long lastMessageId) {
        messageMapper.updateRead(memberId, partnerId, lastMessageId);
        return new MessageUnreadResponse(messageMapper.countUnread(memberId));
    }

    // 내 쪽지함에서만 숨긴다. 상대 쪽지함과 신고 처리용 원본은 그대로 남는다.
    @Transactional
    public MessageUnreadResponse deleteConversation(Long memberId, Long partnerId, Long lastMessageId) {
        int deletedCount = messageMapper.deleteReceived(memberId, partnerId, lastMessageId)
                + messageMapper.deleteSent(memberId, partnerId, lastMessageId);
        if (deletedCount == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "이미 삭제했거나 없는 쪽지입니다.");
        }
        log.info("쪽지 대화 삭제. memberId={}, partnerId={}, {}건", memberId, partnerId, deletedCount);
        return new MessageUnreadResponse(messageMapper.countUnread(memberId));
    }
}