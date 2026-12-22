(() => {
    const byId = id => document.getElementById(id);
    const {get, patch, el} = MelinkApi;
    const base = '/api/admin/users';
    const adminId = document.querySelector('.users').dataset.adminId;
    const filters = byId('filters');
    const rows = byId('rows');
    const pages = byId('pages');
    const detail = byId('detail');
    const change = byId('change');
    const dialog = byId('confirm');
    const reason = byId('reason');
    const notice = byId('notice');
    const statusNames = {ACTIVE: '정상', SUSPENDED: '정지', WITHDRAWN: '탈퇴'};
    const plans = {ACTIVE: '유료', NONE: '무료', EXPIRED: '만료', CANCELED: '해지', CANCELLED: '해지'};
    let query = {keyword: '', suspended: false};
    let page = 0;
    let selected;
    let version = 0;
    let pending = false;

    function clearDetail() {
        selected = null;
        detail.replaceChildren();
        byId('hint').textContent = '목록에서 회원을 선택하세요.';
        change.disabled = true;
        change.textContent = '이용 정지 / 정지 해제';
        rows.querySelector('.selected')?.classList.remove('selected');
    }

    function field(name, value) {
        detail.append(el('dt', '', name), el('dd', '', value ?? '미연동'));
    }

    function schoolNames(list) {
        return list == null ? null : list.join(', ') || '없음';
    }

    async function select(row, id) {
        const request = ++version;
        clearDetail();
        notice.textContent = '';
        byId('hint').textContent = '조회 중…';
        try {
            const data = await get(base + '/' + id);
            if (request !== version) return;
            row.classList.add('selected');
            const member = data.member;
            selected = member;
            const self = String(id) === adminId;
            byId('hint').textContent = self ? '본인 계정은 정지할 수 없습니다.' : '';
            field('닉네임', member.nickname);
            field('이메일', member.email);
            field('팔로우 학교', schoolNames(data.followedSchools));
            field('자녀 학교', schoolNames(data.childSchools));
            field('구독 상태', plans[member.subscriptionStatus] ?? member.subscriptionStatus);
            field('회원 상태', statusNames[member.status] ?? member.status);
            if (data.suspensionReason) field('정지 사유', data.suspensionReason);
            change.disabled = self || !['ACTIVE', 'SUSPENDED'].includes(member.status);
            change.textContent = member.status === 'SUSPENDED' ? '정지 해제' : '이용 정지';
        } catch (error) {
            if (request === version) byId('hint').textContent = error.message;
        }
    }

    function renderMember(member) {
        const row = el('tr');
        const name = el('td');
        name.append(el('button', '', member.nickname));
        const state = el('td');
        state.append(el('span', member.status === 'SUSPENDED' ? 'badge suspended' : 'badge',
            statusNames[member.status] ?? member.status));
        row.append(name, el('td', '', member.email),
            el('td', '', plans[member.subscriptionStatus] ?? member.subscriptionStatus ?? '미연동'),
            el('td', '', member.createdAt?.slice(0, 10) ?? '—'), state);
        row.onclick = () => select(row, member.memberId);
        rows.append(row);
    }

    function pageButton(label, index) {
        const button = el('button', '', label);
        if (index === page) button.setAttribute('aria-current', 'page');
        button.onclick = () => load(index);
        pages.append(button);
    }

    async function load(index = 0, message = '') {
        const request = ++version;
        clearDetail();
        rows.replaceChildren();
        pages.replaceChildren();
        byId('count').textContent = '';
        byId('empty').hidden = true;
        notice.textContent = '조회 중…';
        try {
            const data = await get(base + '?' + new URLSearchParams({...query, page: index}));
            if (request !== version) return;
            const count = Math.ceil(data.total / data.size);
            if (index > 0 && index >= count) return load(Math.max(0, count - 1), message);
            page = index;
            notice.textContent = message;
            byId('count').textContent = data.total + '명';
            byId('empty').hidden = data.total > 0;
            data.members.forEach(renderMember);
            if (page > 0) pageButton('이전', page - 1);
            const start = Math.max(0, Math.min(page - 2, count - 5));
            for (let i = start; i < Math.min(count, start + 5); i++) pageButton(String(i + 1), i);
            if (page + 1 < count) pageButton('다음', page + 1);
        } catch (error) {
            if (request === version) notice.textContent = error.message;
        }
    }

    function search() {
        query = {keyword: byId('keyword').value.trim(), suspended: filters.elements.status.value === 'suspended'};
        load();
    }

    filters.onsubmit = event => { event.preventDefault(); search(); };
    filters.querySelectorAll('input[type=radio]').forEach(input => input.onchange = search);
    byId('reset').onclick = () => { filters.reset(); search(); };

    change.onclick = () => {
        if (!selected) return;
        const suspend = selected.status === 'ACTIVE';
        byId('question').textContent = suspend ? '이용을 정지할까요?' : '정지를 해제할까요?';
        byId('target').textContent = selected.nickname + ' · ' + selected.email;
        byId('reason-label').hidden = !suspend;
        reason.required = suspend;
        reason.value = byId('error').textContent = '';
        byId('apply').textContent = change.textContent;
        dialog.showModal();
    };
    dialog.oncancel = event => { if (pending) event.preventDefault(); };
    byId('cancel').onclick = () => dialog.close();
    byId('decision').onsubmit = async event => {
        event.preventDefault();
        if (pending || !selected) return;
        const suspended = selected.status === 'ACTIVE';
        if (suspended && !reason.value.trim()) {
            byId('error').textContent = '정지 사유를 입력하세요.';
            return;
        }
        pending = byId('apply').disabled = byId('cancel').disabled = true;
        try {
            await patch(base + '/' + selected.memberId + '/status', {suspended, reason: reason.value.trim()});
            dialog.close();
            load(page, suspended ? '회원 이용을 정지했습니다.' : '정지를 해제했습니다.');
        } catch (error) {
            byId('error').textContent = error.message;
        } finally {
            pending = byId('apply').disabled = byId('cancel').disabled = false;
        }
    };
    load();
})();
