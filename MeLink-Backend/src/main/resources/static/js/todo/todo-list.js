// 할 일 화면: 목록 + 완료 체크 + 수정·삭제 + 구글 캘린더 연동 상태
document.addEventListener('DOMContentLoaded', () => {
    const LETTER_URL = '/letters/';   // 가정통신문 상세 주소 (화면설계서 SCR-07)

    const todoBody = document.getElementById('todoBody');
    const todoList = document.getElementById('todoList');
    const template = document.getElementById('todoTemplate');
    const editDialog = document.getElementById('editDialog');
    const editTitle = document.getElementById('editTitle');
    const editDueDate = document.getElementById('editDueDate');
    const editSubmit = document.getElementById('editSubmit');
    const texts = todoBody.dataset;
    const unit = texts.unitText || '';   // 한국어는 "건", 베트남어는 없음

    let editingId = null;

    // ===== 목록 =====
    async function loadTodos() {
        try {
            const todos = await MelinkApi.get('/api/tasks');
            todoBody.classList.remove('hidden');
            todoList.innerHTML = '';
            todos.forEach(todo => todoList.appendChild(makeTodo(todo)));
            document.getElementById('emptyMessage').classList.toggle('hidden', todos.length > 0);
            showCounts(todos);
            syncCalendar();   // 바뀐 할 일을 구글 캘린더에도 반영 (끝날 때까지 기다리지 않는다)
        } catch (e) {
            // 무료 회원이면 목록 대신 구독 안내를 보여 준다
            if (e.status === 403) {
                todoBody.classList.add('hidden');
                document.getElementById('lockedGuide').classList.remove('hidden');
                return;
            }
            showAlert(e);
        }
    }

    function showAlert(e) {
        alert(e.status === 401 ? texts.loginText : e.message);
    }

    // 마감이 지난 할 일은 "남은 할 일"에만 센다
    function showCounts(todos) {
        const remain = todos.filter(todo => !todo.completed);
        const dueWithin = days => remain.filter(todo => {
            const left = daysLeft(todo.dueDate);
            return left !== null && left >= 0 && left <= days;
        }).length;
        document.getElementById('remainCount').textContent = remain.length + unit;
        document.getElementById('d1Count').textContent = dueWithin(1) + unit;
        document.getElementById('d3Count').textContent = dueWithin(3) + unit;
        document.getElementById('doneCount').textContent = (todos.length - remain.length) + unit;
    }

    function makeTodo(todo) {
        const li = template.content.firstElementChild.cloneNode(true);
        const find = selector => li.querySelector(selector);
        li.classList.toggle('is-done', todo.completed);

        find('.todo-title').textContent = todo.taskTitle;
        if (todo.completed) {
            find('.todo-date').textContent = '— ' + texts.doneText;
        } else {
            if (todo.dueDate) find('.todo-date').textContent = '· ' + shortDate(todo.dueDate);
            showBadge(find('.todo-badge'), daysLeft(todo.dueDate));
            find('.todo-reply').classList.toggle('hidden', !todo.replyRequired);
        }
        if (todo.taskDescription) {
            find('.todo-description').textContent = todo.taskDescription;
            find('.todo-description').classList.remove('hidden');
        }
        if (todo.noticeId) {
            find('.todo-source').title = todo.noticeTitle;
            find('.todo-source').href = LETTER_URL + todo.noticeId;
            find('.todo-source').classList.remove('hidden');
        }

        const check = find('.todo-check');
        check.checked = todo.completed;
        check.addEventListener('change', () => changeCompleted(check, todo.taskId));
        find('.todo-edit').addEventListener('click', () => openEdit(todo));
        find('.todo-delete').addEventListener('click', () => deleteTodo(todo.taskId));
        return li;
    }

    // 오늘·D-1은 주황, D-2·D-3은 노랑, 지난 것은 테두리만. 4일 넘게 남았으면 배지 없음
    function showBadge(badge, left) {
        if (left === null || left > 3) return;
        badge.textContent = left < 0 ? texts.overdueText : (left === 0 ? 'D-Day' : 'D-' + left);
        badge.classList.add(left < 0 ? 'fbadge-line' : (left <= 1 ? 'fbadge-orange' : 'fbadge-yellow'));
        badge.classList.remove('hidden');
    }

    // "2026-12-09" → "12/9"
    function shortDate(dateText) {
        const [, month, day] = dateText.split('-');
        return Number(month) + '/' + Number(day);
    }

    // "2026-12-29" → 오늘부터 남은 날수 (지났으면 음수, 마감이 없으면 null)
    function daysLeft(dateText) {
        if (!dateText) return null;
        const today = new Date();
        today.setHours(0, 0, 0, 0);
        return Math.round((new Date(dateText + 'T00:00:00') - today) / 86400000);
    }

    // ===== 완료 체크 =====
    async function changeCompleted(check, taskId) {
        check.disabled = true;
        try {
            await MelinkApi.patch('/api/tasks/' + taskId + '/completed', { completed: check.checked });
            await loadTodos();
        } catch (e) {
            // 저장에 실패하면 체크를 원래대로
            check.checked = !check.checked;
            check.disabled = false;
            showAlert(e);
        }
    }

    // ===== 수정 =====
    function openEdit(todo) {
        editingId = todo.taskId;
        editTitle.value = todo.taskTitle;
        editDueDate.value = todo.dueDate || '';
        showEditError('');
        editDialog.showModal();
    }

    function showEditError(text) {
        const error = document.getElementById('editError');
        error.textContent = text;
        error.classList.toggle('hidden', !text);
    }

    document.getElementById('editCancel').addEventListener('click', () => editDialog.close());

    document.getElementById('editForm').addEventListener('submit', async (event) => {
        event.preventDefault();
        const title = editTitle.value.trim();
        if (!title || !editDueDate.value) {
            showEditError(texts.requiredText);
            return;
        }
        editSubmit.disabled = true;
        try {
            await MelinkApi.patch('/api/tasks/' + editingId, { taskTitle: title, dueDate: editDueDate.value });
            editDialog.close();
            await loadTodos();
        } catch (e) {
            showEditError(e.status === 401 ? texts.loginText : e.message);
        } finally {
            editSubmit.disabled = false;
        }
    });

    // ===== 삭제 =====
    async function deleteTodo(taskId) {
        if (!confirm(texts.deleteText)) return;
        try {
            await MelinkApi.remove('/api/tasks/' + taskId);
            await loadTodos();
        } catch (e) {
            showAlert(e);
        }
    }

    // ===== 구글 캘린더 =====
    const CALENDAR_STATUS = {
        OFF: texts.calendarOff,
        CONNECTED: texts.calendarOn,
        RECONNECT: texts.calendarReconnect
    };

    async function syncCalendar() {
        try {
            showCalendar(await MelinkApi.post('/api/calendar/sync'));
        } catch (e) {
            document.getElementById('calendarStatus').textContent = texts.calendarError;
        }
    }

    function showCalendar(calendar) {
        const connected = calendar.status === 'CONNECTED';
        document.getElementById('calendarStatus').textContent = CALENDAR_STATUS[calendar.status];
        document.getElementById('calendarButton').textContent =
            calendar.status === 'OFF' ? texts.calendarConnectButton : texts.calendarAgainButton;

        const email = document.getElementById('calendarEmail');
        email.textContent = calendar.email || '';
        email.classList.toggle('hidden', !calendar.email);
        document.getElementById('calendarSynced').textContent = calendar.syncedCount + unit;
        document.getElementById('calendarCount').classList.toggle('hidden', !connected);

        if (calendar.status === 'RECONNECT') {
            showCalendarError(texts.calendarReconnectReason);
        } else if (calendar.failedCount > 0) {
            showCalendarError(texts.calendarFailedReason + ' (' + calendar.failedCount + unit + ')');
        } else if (connected) {
            showCalendarError('');
        }
    }

    function showCalendarError(text) {
        const error = document.getElementById('calendarError');
        error.textContent = text;
        error.classList.toggle('hidden', !text);
    }

    // 구글 연결에 실패하면 /tasks?calendar=사유 로 돌아온다. 사유를 보여 주고 주소는 깨끗하게 되돌린다.
    function showConnectResult() {
        const params = new URLSearchParams(location.search);
        const reasons = {
            preparing: texts.calendarPreparing,
            denied: texts.calendarDenied,
            failed: texts.calendarFailed
        };
        const reason = reasons[params.get('calendar')];
        if (!reason) return;
        showCalendarError(reason);
        params.delete('calendar');
        const query = params.toString();
        history.replaceState(null, '', location.pathname + (query ? '?' + query : ''));
    }

    showConnectResult();

    loadTodos();
});
