// 쪽지함 화면: 왼쪽 상대별 목록 + 오른쪽 대화
document.addEventListener('DOMContentLoaded', () => {
    const PAGE_SIZE = 20;   // 서버의 CONVERSATION_PAGE_SIZE와 같은 값

    const layout = document.getElementById('messageLayout');
    const emptyGuide = document.getElementById('emptyGuide');
    const conversationList = document.getElementById('conversationList');
    const moreButton = document.getElementById('moreButton');
    const conversationBox = document.getElementById('conversation');
    const selectGuide = document.getElementById('selectGuide');
    const messageScroll = document.getElementById('messageScroll');
    const messageList = document.getElementById('messageList');
    const olderButton = document.getElementById('olderButton');
    const replyInput = document.getElementById('replyInput');
    const replyButton = document.getElementById('replyButton');
    const replyError = document.getElementById('replyError');
    const deleteButton = document.getElementById('deleteButton');

    let page = 0;
    let current = null;         // 지금 열어 둔 대화 상대
    let oldestMessageId = null;
    let latestMessageId = null;

    function showAlert(e) {
        alert(e.status === 401 ? '로그인이 필요해요.' : e.message);
    }

    // ===== 왼쪽 목록 =====
    async function loadConversations() {
        const conversations = await MelinkApi.get('/api/messages/conversations?page=' + page);
        if (page === 0) conversationList.innerHTML = '';
        conversations.forEach(item => conversationList.appendChild(makeConversation(item)));
        moreButton.classList.toggle('hidden', conversations.length < PAGE_SIZE);

        const empty = conversationList.children.length === 0;
        emptyGuide.classList.toggle('hidden', !empty);
        layout.classList.toggle('hidden', empty);
    }

    // 목록을 처음부터 다시 (새 쪽지를 보내거나 지운 뒤)
    async function reloadConversations() {
        page = 0;
        await loadConversations();
    }

    function makeConversation(item) {
        const li = MelinkApi.el('li');
        const button = MelinkApi.el('button', 'conversation-item');
        button.type = 'button';
        button.dataset.partnerId = item.partnerId;
        button.classList.toggle('is-unread', item.unreadCount > 0);
        button.classList.toggle('is-active', current !== null && current.partnerId === item.partnerId);

        const head = MelinkApi.el('span', 'conversation-head');
        head.appendChild(MelinkApi.el('strong', 'conversation-name', item.partnerNickname));
        // 안 읽은 쪽지가 있으면 오른쪽에 작은 숫자
        if (item.unreadCount > 0) {
            head.appendChild(MelinkApi.el('span', 'conversation-unread', item.unreadCount > 99 ? '99+' : item.unreadCount));
        }
        button.appendChild(head);
        button.appendChild(MelinkApi.el('span', 'conversation-preview', item.lastContent));
        button.appendChild(MelinkApi.el('span', 'card-meta', MelinkApi.formatDate(item.lastCreatedAt)));
        button.addEventListener('click', () => openConversation(item.partnerId));
        li.appendChild(button);
        return li;
    }

    function showUnread(count) {
        // 헤더의 쪽지 개수를 바꾼다 (message-badge.js)
        if (window.updateMessageBadge) window.updateMessageBadge(count);
    }

    // ===== 오른쪽 대화 =====
    async function openConversation(partnerId) {
        try {
            const detail = await MelinkApi.get('/api/messages/conversations/' + partnerId);
            if (current === null || current.partnerId !== partnerId) {
                replyInput.value = '';
            }
            current = detail.conversation;
            showReplyError('');

            document.getElementById('partnerName').textContent = current.partnerNickname;
            document.getElementById('partnerInitial').textContent = current.partnerNickname.substring(0, 1);
            document.getElementById('partnerSchool').textContent = current.schoolName;
            selectGuide.classList.add('hidden');
            conversationBox.classList.remove('hidden');

            messageList.innerHTML = '';
            showMessages(detail);
            latestMessageId = detail.messages[detail.messages.length - 1].messageId;
            messageScroll.scrollTop = messageScroll.scrollHeight;

            const url = '/api/messages/conversations/' + partnerId + '/read?lastMessageId=' + latestMessageId;
            const result = await MelinkApi.patch(url);
            showUnread(result.unreadCount);
            markActive(partnerId);
        } catch (e) {
            showAlert(e);
        }
    }

    function markActive(partnerId) {
        conversationList.querySelectorAll('.conversation-item').forEach(button => {
            const active = button.dataset.partnerId === String(partnerId);
            button.classList.toggle('is-active', active);
            if (active) {
                button.classList.remove('is-unread');
                const unread = button.querySelector('.conversation-unread');
                if (unread) unread.remove();
            }
        });
    }

    // 받아 온 쪽지를 목록 맨 앞에 끼워 넣는다 (서버가 오래된 순으로 준다)
    function showMessages(detail) {
        const items = detail.messages.map(makeMessage);
        messageList.prepend(...items);
        if (detail.messages.length > 0) oldestMessageId = detail.messages[0].messageId;
        olderButton.classList.toggle('hidden', !detail.hasMore);
    }

    function makeMessage(message) {
        const li = MelinkApi.el('li', message.mine ? 'message mine' : 'message');
        li.appendChild(MelinkApi.el('p', 'message-bubble', message.content));

        const info = MelinkApi.el('span', 'message-time', MelinkApi.formatDate(message.createdAt));
        info.appendChild(message.mine ? makeCheck(message.isRead) : makeReportButton(message.messageId));
        li.appendChild(info);
        return li;
    }

    // 내가 보낸 쪽지의 체크 표시: ✓ 보냄, ✓✓ 상대가 읽음
    function makeCheck(isRead) {
        const check = MelinkApi.el('span', isRead ? 'message-check is-read' : 'message-check', isRead ? '✓✓' : '✓');
        const text = isRead ? messageList.dataset.readText : messageList.dataset.sentText;
        check.title = text;
        check.setAttribute('role', 'img');
        check.setAttribute('aria-label', text);
        return check;
    }

    // 받은 쪽지 옆의 신고 버튼
    function makeReportButton(messageId) {
        const button = MelinkApi.el('button', 'text-button message-report', messageList.dataset.reportText);
        button.type = 'button';
        button.addEventListener('click', () => ReportDialog.open('MESSAGE', messageId));
        return button;
    }

    olderButton.addEventListener('click', async () => {
        olderButton.disabled = true;
        try {
            const detail = await MelinkApi.get(
                '/api/messages/conversations/' + current.partnerId + '?beforeId=' + oldestMessageId);
            // 보던 자리가 움직이지 않게, 늘어난 높이만큼 스크롤을 내린다
            const before = messageScroll.scrollHeight;
            showMessages(detail);
            messageScroll.scrollTop += messageScroll.scrollHeight - before;
        } catch (e) {
            showAlert(e);
        } finally {
            olderButton.disabled = false;
        }
    });

    // ===== 답장 =====
    function showReplyError(text) {
        replyError.textContent = text;
        replyError.classList.toggle('hidden', !text);
    }

    document.getElementById('replyForm').addEventListener('submit', async (event) => {
        event.preventDefault();
        const content = replyInput.value.trim();
        if (!content) {
            showReplyError('내용을 입력해 주세요.');
            return;
        }
        replyButton.disabled = true;
        showReplyError('');
        const partnerId = current.partnerId;
        try {
            await MelinkApi.post('/api/messages', {
                receiverId: partnerId,
                schoolId: current.schoolId,
                content: content
            });
        } catch (e) {
            // 실패하면 쓰던 내용을 그대로 두고 이유를 보여 준다 (상대가 언팔로우·탈퇴한 경우 등)
            showReplyError(e.status === 401 ? '로그인이 필요해요.' : e.message);
            return;
        } finally {
            replyButton.disabled = false;
        }
        replyInput.value = '';
        await openConversation(partnerId);
        reloadConversations().catch(showAlert);
    });

    // ===== 삭제 =====
    deleteButton.addEventListener('click', async () => {
        if (!confirm('이 대화를 삭제할까요? 내 쪽지함에서만 사라지고 되돌릴 수 없어요.')) return;
        deleteButton.disabled = true;
        try {
            const result = await MelinkApi.remove(
                '/api/messages/conversations/' + current.partnerId + '?lastMessageId=' + latestMessageId);
            current = null;
            conversationBox.classList.add('hidden');
            selectGuide.classList.remove('hidden');
            showUnread(result.unreadCount);
            await reloadConversations();
        } catch (e) {
            showAlert(e);
        } finally {
            deleteButton.disabled = false;
        }
    });

    moreButton.addEventListener('click', () => {
        page++;
        loadConversations().catch(showAlert);
    });

    // ===== 처음 열 때 =====
    async function start() {
        try {
            await loadConversations();
            const unread = await MelinkApi.get('/api/messages/unread-count');
            showUnread(unread.unreadCount);
        } catch (e) {
            showAlert(e);
            return;
        }
        // /messages?partnerId=5 로 들어오면 그 대화를 바로 연다
        const partnerId = Number(new URLSearchParams(location.search).get('partnerId'));
        if (partnerId) openConversation(partnerId);
    }

    start();
});
