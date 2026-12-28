(function () {
    const root = document.getElementById('alarm-page');
    if (!root) {
        return;
    }

    const msg = root.dataset;

    const listEl = root.querySelector('[data-role="list"]');
    const moreButton = root.querySelector('[data-role="more"]');
    const pinnedCard = root.querySelector('[data-role="pinned"]');
    const pinnedList = root.querySelector('[data-role="pinned-list"]');
    const readAllButton = root.querySelector('[data-role="read-all"]');
    const deleteAllButton = root.querySelector('[data-role="delete-all"]');
    const emailToggle = root.querySelector('[data-role="email-toggle"]');
    const settingMsg = root.querySelector('[data-role="setting-msg"]');
    const filters = root.querySelectorAll('[data-type]');

    let type = '';
    let page = 0;
    let items = [];
    let hasNext = false;

    // 유형별 배지 글자
    const TYPE_LABELS = {
        LETTER: msg.msgTypeLetter,
        DEADLINE: msg.msgTypeDeadline,
        MEAL: msg.msgTypeMeal,
        COMMENT: msg.msgTypeComment,
        MESSAGE: msg.msgTypeMessage,
        PAYMENT: msg.msgTypePayment
    };

    // ----- 요소 만들기 -----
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

    function emptyBox(title, desc, action) {
        const box = el('div', 'alarm-empty');
        box.appendChild(el('strong', null, title));
        if (desc) {
            box.appendChild(el('p', null, desc));
        }
        if (action) {
            box.appendChild(action);
        }
        return box;
    }

    // ----- CSRF (PATCH·DELETE 요청용) -----
    function csrfHeaders() {
        const headers = { Accept: 'application/json' };

        const tokenMeta = document.querySelector('meta[name="_csrf"]');
        const headerMeta = document.querySelector('meta[name="_csrf_header"]');
        if (tokenMeta && headerMeta) {
            headers[headerMeta.content] = tokenMeta.content;
            return headers;
        }

        const cookies = document.cookie.split(';');
        for (let i = 0; i < cookies.length; i++) {
            const pair = cookies[i].trim().split('=');
            if (pair[0] === 'XSRF-TOKEN') {
                headers['X-XSRF-TOKEN'] = decodeURIComponent(pair[1]);
            }
        }
        return headers;
    }

    // ----- 시간 표시 -----
    // 방금 전 / 5분 전 / 3시간 전 / 2일 전 / 12.20
    function timeText(iso) {
        const created = new Date(iso);
        const minutes = Math.floor((Date.now() - created.getTime()) / 60000);

        if (minutes < 1) {
            return msg.msgJustNow;
        }
        if (minutes < 60) {
            return msg.msgMinutes.replace('{0}', minutes);
        }
        const hours = Math.floor(minutes / 60);
        if (hours < 24) {
            return msg.msgHours.replace('{0}', hours);
        }
        const days = Math.floor(hours / 24);
        if (days < 7) {
            return msg.msgDays.replace('{0}', days);
        }
        return (created.getMonth() + 1) + '.' + created.getDate();
    }

    // ----- 알림 누르면 갈 화면 -----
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
                return null;
        }
    }

    // 읽음 처리 후 관련 화면으로 이동
    async function openAlarm(alarm) {
        if (!alarm.read) {
            try {
                await fetch('/api/alarms/' + alarm.notificationId + '/read', {
                    method: 'PATCH',
                    headers: csrfHeaders()
                });
            } catch (e) {
                console.error('[alarm] 읽음 처리 실패', e);
            }
        }

        const link = linkOf(alarm);
        if (link) {
            location.href = link;
            return;
        }
        alarm.read = true;
        renderList();
    }

    // ----- GNB 빨간 점 갱신 -----
    function updateBadge(unreadCount) {
        const badges = document.querySelectorAll('[data-role="alarm-badge"]');
        for (let i = 0; i < badges.length; i++) {
            badges[i].hidden = unreadCount === 0;
        }
    }

    // ----- 삭제 실패 안내 (3초 뒤 사라짐) -----
    function showDeleteError() {
        const old = root.querySelector('.alarm-delete-error');
        if (old) {
            old.remove();
        }
        const notice = el('p', 'alarm-delete-error', msg.msgDeleteError);
        notice.setAttribute('role', 'alert');
        listEl.parentNode.insertBefore(notice, listEl);
        setTimeout(function () {
            notice.remove();
        }, 3000);
    }

    // 알림 1개 삭제
    async function deleteAlarm(alarm, button) {
        button.disabled = true;
        try {
            const res = await fetch('/api/alarms/' + alarm.notificationId, {
                method: 'DELETE',
                headers: csrfHeaders()
            });
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            const unreadCount = await res.json();
            updateBadge(unreadCount);

            for (let i = 0; i < items.length; i++) {
                if (items[i].notificationId === alarm.notificationId) {
                    items.splice(i, 1);
                    break;
                }
            }

            // 안 읽은 마감 알림이면 상단 고정 카드도 바뀌어야 하고,
            // 이 페이지를 다 지웠는데 다음 페이지가 있으면 다시 불러옴
            if ((alarm.notificationType === 'DEADLINE' && !alarm.read) || (items.length === 0 && hasNext)) {
                load(true);
                return;
            }
            renderList();
        } catch (e) {
            console.error('[alarm] 알림 삭제 실패', e);
            button.disabled = false;
            showDeleteError();
        }
    }

    // ----- 그리기 -----
    // 카드 버튼 안에 삭제 버튼을 넣을 수 없어서 div로 감싸고 나란히 둠
    function alarmRow(alarm) {
        const item = el('div', 'alarm-item');

        const row = el('button', 'alarm-row');
        row.type = 'button';
        if (!alarm.read) {
            row.classList.add('is-unread');
        }

        row.appendChild(el('span', 'alarm-dot'));
        row.appendChild(el('span', 'alarm-badge', TYPE_LABELS[alarm.notificationType] || ''));

        const text = el('span', 'alarm-text');
        text.appendChild(el('span', 'alarm-row-title', alarm.title));
        if (alarm.content) {
            text.appendChild(el('span', 'alarm-row-content', alarm.content));
        }
        row.appendChild(text);

        row.appendChild(el('span', 'alarm-time', timeText(alarm.createdAt)));

        row.addEventListener('click', function () {
            openAlarm(alarm);
        });

        const deleteButton = el('button', 'alarm-delete', '✕');
        deleteButton.type = 'button';
        deleteButton.setAttribute('aria-label', msg.msgDelete);
        deleteButton.title = msg.msgDelete;
        deleteButton.addEventListener('click', function () {
            deleteAlarm(alarm, deleteButton);
        });

        item.appendChild(row);
        item.appendChild(deleteButton);
        return item;
    }

    function renderList() {
        if (items.length === 0) {
            listEl.replaceChildren(emptyBox(msg.msgEmpty, msg.msgEmptyDesc));
            return;
        }
        const nodes = [];
        for (let i = 0; i < items.length; i++) {
            nodes.push(alarmRow(items[i]));
        }
        listEl.replaceChildren(...nodes);
    }

    function renderPinned(pinned) {
        pinnedCard.hidden = pinned.length === 0;

        const nodes = [];
        for (let i = 0; i < pinned.length; i++) {
            const alarm = pinned[i];
            const row = el('button', 'alarm-pinned-row');
            row.type = 'button';
            row.appendChild(el('span', 'alarm-badge is-strong', TYPE_LABELS.DEADLINE));
            row.appendChild(el('span', null, alarm.title));
            row.addEventListener('click', function () {
                openAlarm(alarm);
            });
            nodes.push(row);
        }
        pinnedList.replaceChildren(...nodes);
    }

    // ----- 불러오기 -----
    // reset이 true면 처음부터, false면 다음 페이지를 이어 붙임
    async function load(reset) {
        if (reset) {
            page = 0;
            items = [];
            listEl.replaceChildren(el('p', 'alarm-empty', msg.msgLoading));
        }

        const params = new URLSearchParams({ page: page });
        if (type) {
            params.set('type', type);
        }

        try {
            const res = await fetch('/api/alarms?' + params.toString(), {
                headers: { Accept: 'application/json' }
            });
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            const data = await res.json();

            for (let i = 0; i < data.items.length; i++) {
                items.push(data.items[i]);
            }
            hasNext = data.hasNext;
            moreButton.hidden = !data.hasNext;
            updateBadge(data.unreadCount);
            renderPinned(data.pinned);
            renderList();
        } catch (e) {
            console.error('[alarm] 알림 불러오기 실패', e);
            const retry = el('button', null, msg.msgRetry);
            retry.type = 'button';
            retry.addEventListener('click', function () {
                load(true);
            });
            listEl.replaceChildren(emptyBox(msg.msgError, null, retry));
            moreButton.hidden = true;
        }
    }

    // ----- 수신 설정 -----
    function showSettingMsg(text, isError) {
        settingMsg.textContent = text;
        settingMsg.classList.toggle('is-error', isError);
    }

    async function loadSetting() {
        try {
            const res = await fetch('/api/alarms/settings', {
                headers: { Accept: 'application/json' }
            });
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            const data = await res.json();
            emailToggle.checked = data.emailEnabled;
            emailToggle.disabled = false;
        } catch (e) {
            console.error('[alarm] 수신 설정 불러오기 실패', e);
            showSettingMsg(msg.msgSettingError, true);
        }
    }

    async function saveEmailSetting() {
        const wanted = emailToggle.checked;
        emailToggle.disabled = true;

        const headers = csrfHeaders();
        headers['Content-Type'] = 'application/json';

        try {
            const res = await fetch('/api/alarms/settings', {
                method: 'PATCH',
                headers: headers,
                body: JSON.stringify({ emailEnabled: wanted })
            });
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            const data = await res.json();
            emailToggle.checked = data.emailEnabled;
            showSettingMsg(data.emailEnabled ? msg.msgSettingOn : msg.msgSettingOff, false);
        } catch (e) {
            console.error('[alarm] 수신 설정 저장 실패', e);
            emailToggle.checked = !wanted;   // 실패하면 원래대로
            showSettingMsg(msg.msgSettingError, true);
        } finally {
            emailToggle.disabled = false;
        }
    }

    // ----- 이벤트 -----
    for (let i = 0; i < filters.length; i++) {
        filters[i].addEventListener('click', function () {
            type = this.dataset.type;
            for (let j = 0; j < filters.length; j++) {
                filters[j].classList.toggle('is-active', filters[j] === this);
            }
            load(true);
        });
    }

    moreButton.addEventListener('click', function () {
        page = page + 1;
        load(false);
    });

    readAllButton.addEventListener('click', async function () {
        try {
            const res = await fetch('/api/alarms/read-all', {
                method: 'PATCH',
                headers: csrfHeaders()
            });
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            load(true);
        } catch (e) {
            console.error('[alarm] 모두 읽음 실패', e);
        }
    });

    // 모두 삭제: 고른 유형과 관계없이 전부 지움
    deleteAllButton.addEventListener('click', async function () {
        if (!confirm(msg.msgDeleteAllConfirm)) {
            return;
        }
        deleteAllButton.disabled = true;
        try {
            const res = await fetch('/api/alarms', {
                method: 'DELETE',
                headers: csrfHeaders()
            });
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            load(true);
        } catch (e) {
            console.error('[alarm] 모두 삭제 실패', e);
            showDeleteError();
        } finally {
            deleteAllButton.disabled = false;
        }
    });

    emailToggle.addEventListener('change', saveEmailSetting);

    // 실시간 알림이 오면 목록 새로고침 (alarm-sse.js가 보냄)
    window.addEventListener('melink:alarm', function () {
        load(true);
    });

    load(true);
    loadSetting();
})();