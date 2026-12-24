// GNB 알림 배지: 안 읽은 알림이 있으면 점 표시
(function () {
    const badge = document.querySelector('[data-role="alarm-badge"]');
    if (!badge) {
        return;
    }

    fetch('/api/alarms/unread-count', { headers: { Accept: 'application/json' } })
        .then(function (res) {
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            return res.json();
        })
        .then(function (count) {
            badge.hidden = count <= 0;
        })
        .catch(function () {
            badge.hidden = true;   // 로그인 안 했거나 실패하면 숨김
        });
})();