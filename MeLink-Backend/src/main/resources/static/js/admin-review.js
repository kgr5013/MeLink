(() => {
    const {el, get, patch, formatDate} = MelinkApi;
    const byId = id => document.getElementById(id);
    const form = byId('filters');
    const params = new URLSearchParams(location.search);
    const list = byId('results');
    const notice = byId('notice');
    const endpoint = '/api/admin/review';
    form.elements.type.value = params.get('targetType') === 'MEAL_ITEM' ? 'MEAL_ITEM' : 'NOTICE';
    form.elements.id.value = params.get('targetId') || '';
    let page = 0, query, version = 0;
    // [서버에 보낼 이름, 화면에 보일 이름, 입력 칸 줄 수]
    const editFields = {
        NOTICE: [['titleVi', '베트남어 제목', 1], ['summaryKo', '한국어 요약', 2], ['summaryVi', '베트남어 요약', 2],
            ['contentKo', '한국어 정리문', 8], ['contentVi', '베트남어 정리문', 8]],
        MEAL_ITEM: [['titleVi', '베트남어 메뉴 이름', 1], ['contentVi', '베트남어 재료 설명', 4]]
    };
    const editHelp = {
        NOTICE: '저장하면 학부모 화면에 바로 반영되고 검수 완료로 기록됩니다. 정리문은 "- 항목: 내용" 모양을 한 줄씩 지켜 주세요.',
        MEAL_ITEM: '저장하면 이름이 같은 급식 메뉴에 모두 반영되고 이 항목은 검수 완료로 기록됩니다.'
    };

    function openEditor(row, item, type, current) {
        const editor = el('form', 'review-edit');
        const inputs = {};
        editor.append(el('p', 'help', editHelp[type]));
        for (const [name, label, lines] of editFields[type]) {
            const box = el('label', '', label);
            const input = el('textarea');
            input.rows = lines;
            input.value = item[name] || '';
            inputs[name] = input;
            box.append(input);
            editor.append(box);
        }
        const error = el('p', 'edit-error');
        error.setAttribute('role', 'alert');
        const cancel = el('button', '', '취소');
        cancel.type = 'button';
        const save = el('button', '', '저장');
        const actions = el('div', 'actions');
        actions.append(cancel, save);
        editor.append(error, actions);
        const buttons = row.querySelector('.review-actions');
        buttons.hidden = true;
        cancel.onclick = () => {
            editor.remove();
            buttons.hidden = false;
        };
        editor.onsubmit = async event => {
            event.preventDefault();
            const body = {};
            for (const name in inputs) body[name] = inputs[name].value;
            error.textContent = '';
            save.disabled = cancel.disabled = true;
            try {
                await patch(endpoint + '/' + item.id + '/content?type=' + type, body);
                if (current === version) await load(page, item.id);
            } catch (failure) {
                error.textContent = failure.message;
                save.disabled = cancel.disabled = false;
            }
        };
        row.append(editor);
        editor.querySelector('textarea').focus();
    }

    function render(item, type, current, savedId) {
        const row = el('details');
        row.open = !!query.get('id') || item.id === savedId;
        const state = item.reviewedAt ? '검수 완료 · ' + formatDate(item.reviewedAt) : '검수 대기';
        row.append(el('summary', '', '#' + item.id + '  ' + item.title + ' · ' + state));
        for (const [label, value] of [['원문', item.source], ...(type === 'NOTICE' ? [['베트남어 제목', item.titleVi]] : []), ['한국어', item.korean], ['베트남어', item.vietnamese]]) {
            row.append(el('strong', '', label), el('p', '', value || '내용 없음'));
        }
        const actions = el('div', 'review-actions');
        const edit = el('button', '', '수정');
        edit.onclick = () => openEditor(row, item, type, current);
        actions.append(edit);
        row.append(actions);
        if (!item.reviewedAt) {
            const button = el('button', '', '검수 완료');
            button.onclick = async () => {
                if (!confirm('이 결과를 검수 완료로 기록할까요? 신고 처리는 별도로 진행해 주세요.')) return;
                button.disabled = true;
                try {
                    await patch(endpoint + '/' + item.id + '?type=' + type);
                    if (current === version) await load(page);
                } catch (error) {
                    if (current === version) notice.textContent = error.message;
                    button.disabled = false;
                }
            };
            actions.append(button);
        }
        list.append(row);
    }

    async function load(index, savedId) {
        const current = ++version;
        list.replaceChildren();
        notice.textContent = '조회 중…';
        byId('prev').disabled = byId('next').disabled = true;
        query.set('page', index);
        try {
            const data = await get(endpoint + '?' + query);
            if (current !== version) return;
            page = index;
            notice.textContent = savedId ? '수정한 내용을 저장했습니다.' : data.items.length ? '제목을 눌러 원문과 결과를 비교하세요.' : '검수할 결과가 없습니다.';
            data.items.forEach(item => render(item, query.get('type'), current, savedId));
            byId('page').textContent = (page + 1) + ' 페이지';
            byId('prev').disabled = !page;
            byId('next').disabled = !data.hasNext;
        } catch (error) {
            if (current === version) notice.textContent = error.message;
        }
    }
    form.onsubmit = event => {
        event.preventDefault();
        query = new URLSearchParams(new FormData(form));
        if (!query.get('id')) query.delete('id');
        load(0);
    };
    byId('prev').onclick = () => load(page - 1);
    byId('next').onclick = () => load(page + 1);
    form.requestSubmit();
})();
