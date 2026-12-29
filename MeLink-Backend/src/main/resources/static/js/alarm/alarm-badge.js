// 헤더 "알림" 옆 안 읽은 개수
(function () {
    window.updateAlarmBadge = function (count) {
        document.querySelectorAll('[data-role="alarm-badge"]').forEach(function (badge) {
            badge.textContent = count > 99 ? '99+' : count;
            badge.hidden = count <= 0;
        });
    };

    window.refreshAlarmBadge = function () {
        fetch('/api/alarms/unread-count', { headers: { Accept: 'application/json' } })
            .then(function (res) {
                if (!res.ok) {
                    throw new Error('HTTP ' + res.status);
                }
                return res.json();
            })
            .then(window.updateAlarmBadge)
            .catch(function () {
                window.updateAlarmBadge(0);   // 로그인 안 했거나 실패하면 숨김
            });
    };

    window.refreshAlarmBadge();
})();
