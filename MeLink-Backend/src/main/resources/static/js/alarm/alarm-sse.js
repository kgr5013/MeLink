// 실시간 알림 (SSE): 배너 표시, 헤더 점 켜기, 알림함 새로고침 신호
(function () {
    const root = document.getElementById('alarm-toast-root');
    if (!root || !window.EventSource) {
        return;
    }

    const msg = root.dataset;
    const SHOW_TIME = 5000;   // 배너 보이는 시간
    const MAX_TOASTS = 3;     // 한 번에 보이는 배너 수

    const TYPE_LABELS = {
        LETTER: msg.msgTypeLetter,
        DEADLINE: msg.msgTypeDeadline,
        MEAL: msg.msgTypeMeal,
        COMMENT: msg.msgTypeComment,
        MESSAGE: msg.msgTypeMessage,
        PAYMENT: msg.msgTypePayment
    };

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) {
            node.className = className;
        }
        if (text !== undefined && text !== null) {
            node.textContent = text;
        }
        return node;
    }

    function csrfHeaders() {
        const headers = { Accept: 'application/json' };
        const tokenMeta = document.querySelector('meta[name="_csrf"]');
        const headerMeta = document.querySelector('meta[name="_csrf_header"]');
        if (tokenMeta && headerMeta) {
            headers[headerMeta.content] = tokenMeta.content;
        }
        return headers;
    }

    // 알림 누르면 갈 화면 (alarm-list.js와 같은 규칙)
    function linkOf(alarm) {
        const id = alarm.relatedId;
        switch (alarm.relatedType) {
            case 'LETTER':
                return id ? '/letters/' + id : '/letters';
            case 'POST':
                return id ? '/posts/' + id : '/feed';
            case 'MESSAGE':
                return '/messages';
            case 'MEAL':
                return '/meals';
            case 'TASK':
                return '/tasks';
            case 'SUBSCRIPTION':
                return '/mypage/subscription';
            default:
                return '/notifications';
        }
    }

    function showBadge() {
        const badge = document.querySelector('[data-role="alarm-badge"]');
        if (badge) {
            badge.hidden = false;
        }
    }

    function hideToast(toast) {
        toast.classList.remove('is-show');
        setTimeout(function () {
            toast.remove();
        }, 300);
    }

    function showToast(alarm) {
        const toast = el('a', 'alarm-toast');
        toast.href = linkOf(alarm);

        toast.appendChild(el('span', 'alarm-toast-badge', TYPE_LABELS[alarm.notificationType] || ''));
        toast.appendChild(el('span', 'alarm-toast-title', alarm.title));

        // 누르면 읽음 처리하고 이동 (keepalive: 페이지가 바뀌어도 요청은 끝까지 감)
        toast.addEventListener('click', function () {
            fetch('/api/alarms/' + alarm.notificationId + '/read', {
                method: 'PATCH',
                headers: csrfHeaders(),
                keepalive: true
            });
        });

        // 너무 많이 쌓이면 오래된 것부터 지움
        if (root.children.length >= MAX_TOASTS) {
            root.firstElementChild.remove();
        }
        root.appendChild(toast);

        setTimeout(function () {
            toast.classList.add('is-show');
        }, 10);
        setTimeout(function () {
            hideToast(toast);
        }, SHOW_TIME);
    }

    const source = new EventSource('/api/alarms/stream');

    source.addEventListener('alarm', function (event) {
        const alarm = JSON.parse(event.data);
        showBadge();
        showToast(alarm);
        // 알림함 화면이면 목록 새로고침 (alarm-list.js가 받음)
        window.dispatchEvent(new CustomEvent('melink:alarm', { detail: alarm }));
    });

    source.onerror = function () {
        if (source.readyState === EventSource.CLOSED) {
            console.warn('[alarm] 실시간 알림 연결이 끊겼어요.');
        }
    };

    window.addEventListener('beforeunload', function () {
        source.close();
    });
})();