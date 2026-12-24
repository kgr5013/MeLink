package backend.spring.melinkbackend.message.mapper;

import backend.spring.melinkbackend.message.domain.Message;
import backend.spring.melinkbackend.message.dto.MessageConversationResponse;
import backend.spring.melinkbackend.message.dto.MessageItemResponse;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MessageMapper {

    void saveMessage(Message message);

    // 탈퇴·정지 회원에게는 쪽지를 보낼 수 없다.
    boolean existsActiveMember(@Param("memberId") Long memberId);

    List<MessageConversationResponse> findAllConversations(@Param("memberId") Long memberId,
                                                           @Param("limit") int limit,
                                                           @Param("offset") int offset);

    MessageConversationResponse findConversation(@Param("memberId") Long memberId,
                                                 @Param("partnerId") Long partnerId);

    // 최신순으로 가져온다. beforeId가 있으면 그보다 예전 쪽지만
    List<MessageItemResponse> findMessages(@Param("memberId") Long memberId,
                                           @Param("partnerId") Long partnerId,
                                           @Param("beforeId") Long beforeId,
                                           @Param("limit") int limit);

    int countUnread(@Param("memberId") Long memberId);

    int updateRead(@Param("memberId") Long memberId,
                   @Param("partnerId") Long partnerId,
                   @Param("lastMessageId") Long lastMessageId);

    int deleteReceived(@Param("memberId") Long memberId,
                       @Param("partnerId") Long partnerId,
                       @Param("lastMessageId") Long lastMessageId);

    int deleteSent(@Param("memberId") Long memberId,
                   @Param("partnerId") Long partnerId,
                   @Param("lastMessageId") Long lastMessageId);
}