// 헤더 "쪽지" 옆 안 읽은 개수. 모든 화면의 헤더에서 쓰므로 melink-api.js 없이 혼자 동작한다.
(() => {
    window.updateMessageBadge = (count) => {
        const badge = document.getElementById('messageBadge');
        if (!badge) return;
        badge.textContent = count > 99 ? '99+' : count;
        badge.hidden = count === 0;
    };

    document.addEventListener('DOMContentLoaded', async () => {
        try {
            const response = await fetch('/api/messages/unread-count');
            if (!response.ok) return;
            const json = await response.json();
            window.updateMessageBadge(json.data.unreadCount);
        } catch (e) {
            // 개수만 안 보이는 거라 무시
        }
    });
})();