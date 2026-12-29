(() => {
    const byId = id => document.getElementById(id);
    const {get, patch, remove, el, formatDate} = MelinkApi;
    const reports = document.querySelector('.moderation').dataset.reports === 'true';
    const base = reports ? '/api/admin/reports' : '/api/admin/posts';
    const types = {POST: '게시글', COMMENT: '댓글', MESSAGE: '쪽지', NOTICE: '정리 오류', MEAL_ITEM: '메뉴 오류'};
    const reasons = {SPAM: '스팸·광고', ABUSE: '욕설·비방', PERSONAL_INFO: '개인정보 노출', INAPPROPRIATE: '부적절한 내용',
        WRONG_CONTENT: '내용이 원문과 달라요', WRONG_TRANSLATION: '번역이 이상해요', ETC: '기타'};
    const filters = byId('filters');
    const dialog = byId('confirm');
    const detail = byId('detail');
    const rows = byId('rows');
    let query, page = 0, selected, decision;
    let version = 0;
    let busy = false;

    function clearDetail() {
        selected = null;
        detail.replaceChildren();
        byId('hint').hidden = false;
        for (const id of ['finish', 'hide', 'review']) byId(id).hidden = true;
        rows.querySelector('.selected')?.classList.remove('selected');
    }

    function field(label, value) {
        if (value != null && value !== '') detail.append(el('dt', '', label), el('dd', '', String(value)));
    }

    const completed = r => !!r.processedAt || r.status === 'RESOLVED';

    async function select(item, row) {
        const current = ++version;
        clearDetail();
        row.classList.add('selected');
        byId('notice').textContent = '';
        try {
            const type = reports ? item.targetType : query.get('type');
            const data = reports ? await get(base + '/' + item.reportId) : null;
            if (current !== version) return;
            const original = reports ? data.original : item;
            byId('hint').hidden = true;
            if (reports) {
                const r = data.report;
                field('신고 번호', '#' + r.reportId);
                field('신고 사유', reasons[r.reason] || r.reason);
                field('신고 내용', r.description);
                field('접수 시각', formatDate(r.createdAt));
                field('처리 상태', completed(r) ? '처리 완료' : '미처리');
                if (r.processedBy) field('처리 관리자', '#' + r.processedBy);
                field('처리 시각', formatDate(r.processedAt));
                byId('finish').hidden = completed(r);
                byId('hide').hidden = completed(r) || !data.canHide;
                if (data.review) {
                    byId('review').href = '/admin/review?' + new URLSearchParams({targetType: type, targetId: r.targetId});
                    byId('review').hidden = false;
                }
            } else {
                byId('hide').hidden = false;
            }
            const id = reports ? item.targetId : item.id;
            selected = {type, id, reportId: item.reportId};
            field('대상', (types[type] || type) + ' #' + id);
            if (!original || original.hidden) {
                field('원본 상태', original ? '이미 숨김 처리됨' : '삭제되었거나 조회할 수 없는 대상');
                return;
            }
            field('학교', original.school);
            field('작성자', original.author);
            field('제목', original.title);
            field('원본 내용', original.body);
            field('작성 시각', formatDate(original.createdAt));
        } catch (error) {
            if (current === version) byId('notice').textContent = error.message;
        }
    }

    function addRow(item) {
        const row = el('tr');
        const type = query.get('type');
        const label = (reports ? reasons[item.reason] || item.reason : (type === 'POST' ? item.title : item.body)) || '내용 없음';
        const button = el('button', '', label.slice(0, 40) + (label.length > 40 ? '…' : ''));
        const cell = el('td');
        cell.append(button);
        const state = reports ? (completed(item) ? '처리 완료' : '미처리') : item.author;
        row.append(el('td', '', reports ? types[item.targetType] || item.targetType : item.school),
            cell, el('td', '', state), el('td', '', formatDate(item.createdAt).slice(0, 10)));
        row.onclick = () => select(item, row);
        rows.append(row);
    }

    async function load(index, message = '') {
        const current = ++version;
        clearDetail();
        rows.replaceChildren();
        byId('notice').textContent = message;
        byId('empty').hidden = true;
        byId('prev').disabled = byId('next').disabled = true;
        byId('page').textContent = '';
        query.set('page', index);
        try {
            const result = await get(base + '?' + query);
            if (current !== version) return;
            if (index && !result.items.length) return load(index - 1, message);
            page = index;
            result.items.forEach(addRow);
            byId('empty').hidden = result.items.length > 0;
            byId('prev').disabled = page === 0;
            byId('next').disabled = !result.hasNext;
            byId('page').textContent = (page + 1) + ' 페이지';
        } catch (error) {
            if (current === version) byId('notice').textContent = error.message;
        }
    }

    function search() {
        query = new URLSearchParams(new FormData(filters));
        load(0);
    }

    function confirmAction(hide) {
        if (!selected || busy) return;
        decision = {...selected, hide};
        const {type, id, reportId} = decision;
        byId('question').textContent = hide ? '대상을 숨길까요?' : '신고 처리를 완료할까요?';
        const warning = type === 'COMMENT' ? '답글도 함께 숨겨집니다.'
            : type === 'MESSAGE' ? '발신자와 수신자 모두에게 보이지 않습니다.' : '회원 화면에서 사라집니다.';
        byId('target').textContent = (reports ? '신고 #' + reportId + ' · ' : '') + (types[type] || type)
            + ' #' + id + ' — ' + (hide ? warning : '원본은 변경하지 않습니다.');
        byId('error').textContent = '';
        dialog.showModal();
    }

    byId('apply').onclick = async () => {
        if (busy) return;
        busy = true;
        byId('apply').disabled = byId('cancel').disabled = true;
        const {type, id, reportId, hide} = decision;
        try {
            if (reports) await patch(base + '/' + reportId, {hide});
            else await remove(base + '/' + id + '?type=' + type);
            dialog.close();
            await load(page, hide ? '숨김 처리했습니다.' : '신고 처리를 완료했습니다.');
        } catch (error) {
            byId('error').textContent = error.message;
        } finally {
            busy = false;
            byId('apply').disabled = byId('cancel').disabled = false;
        }
    };
    dialog.oncancel = event => { if (busy) event.preventDefault(); };
    byId('cancel').onclick = () => dialog.close();
    byId('review').onclick = async event => {
        event.preventDefault();
        const url = event.currentTarget.href;
        const current = version;
        try {
            const response = await fetch(url, {method: 'HEAD'});
            if (current !== version) return;
            if (response.ok && !response.redirected) {
                location.assign(url);
            } else {
                byId('notice').textContent = 'AI 검수 화면이 연결되지 않았습니다. 신고 상세에서 원본을 확인해 주세요.';
            }
        } catch {
            if (current === version) byId('notice').textContent = '검수 화면에 연결하지 못했습니다. 다시 시도해 주세요.';
        }
    };
    byId('finish').onclick = () => confirmAction(false);
    byId('hide').onclick = () => confirmAction(true);
    byId('prev').onclick = () => load(page - 1);
    byId('next').onclick = () => load(page + 1);
    filters.onsubmit = event => { event.preventDefault(); search(); };
    filters.onreset = () => setTimeout(search, 0);
    filters.onchange = event => { if (event.target.tagName === 'SELECT') search(); };
    if (!reports) {
        get(base + '/schools').then(schools => {
            for (const school of schools) byId('school').add(new Option(school.schoolName, school.schoolId));
        }).catch(error => { byId('notice').textContent = error.message; });
    }
    search();
})();
