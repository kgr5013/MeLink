// 구독 관리 화면: 현재 상태 조회·해지·결제 이력 (WBS-PAYMENT-011)
(() => {
    const root = document.querySelector('#manage-page');
    const text = root.dataset;
    const statusCard = root.querySelector('#statusCard');
    const historyList = root.querySelector('#historyList');
    const historyEmpty = root.querySelector('#historyEmpty');

    // 무료 회원 상태 카드: 요금제 화면으로 이동하는 링크만 보여준다
    function renderFree() {
        const wrap = MelinkApi.el('div', 'manage-status-body');
        wrap.appendChild(MelinkApi.el('p', 'card-title', text.freeTitle));
        wrap.appendChild(MelinkApi.el('p', 'card-meta', text.freeDesc));
        const link = document.createElement('a');
        link.className = 'btn btn-primary';
        link.href = '/subscription';
        link.textContent = text.freeCta;
        wrap.appendChild(link);
        statusCard.replaceChildren(wrap);
    }

    // 유료 회원 상태 카드: 카드 정보 + 다음 결제일(또는 해지 예정 안내) + 해지 버튼
    function renderPaid(info) {
        const wrap = MelinkApi.el('div', 'manage-status-body');
        wrap.appendChild(MelinkApi.el('p', 'card-title', text.paidTitle));

        if (info.cardCompany) {
            const cardLine = text.cardInfo
                .replace('{0}', info.cardCompany)
                .replace('{1}', info.cardNumberMasked || '');
            wrap.appendChild(MelinkApi.el('p', 'card-meta', cardLine));
        }

        // 이미 해지 신청된 구독: 유예기간 안내만 보여주고 해지 버튼은 숨긴다 (중복 해지 방지)
        if (info.cancelledAt) {
            const notice = text.cancelledNotice.replace('{0}', MelinkApi.formatDate(info.nextBillingAt));
            wrap.appendChild(MelinkApi.el('p', 'manage-notice is-cancelled', notice));
        } else {
            const notice = text.nextBilling.replace('{0}', MelinkApi.formatDate(info.nextBillingAt));
            wrap.appendChild(MelinkApi.el('p', 'manage-notice', notice));

            const button = document.createElement('button');
            button.type = 'button';
            button.className = 'btn btn-cancel';
            button.textContent = text.cancelButton;
            button.onclick = onCancelClick;
            wrap.appendChild(button);
        }

        wrap.appendChild(MelinkApi.el('p', 'cancel-result'));
        statusCard.replaceChildren(wrap);
    }

    async function onCancelClick(event) {
        if (!confirm(text.cancelConfirm)) return;
        const button = event.currentTarget;
        button.disabled = true;
        try {
            await MelinkApi.post('/api/payments/subscription/cancel');
            await loadStatus();
        } catch (error) {
            const msg = statusCard.querySelector('.cancel-result');
            if (msg) msg.textContent = text.cancelFail;
            button.disabled = false;
        }
    }

    async function loadStatus() {
        statusCard.replaceChildren(MelinkApi.el('p', null, text.loading));
        try {
            const info = await MelinkApi.get('/api/payments/subscription');
            info.subscribed ? renderPaid(info) : renderFree();
        } catch {
            renderFree();
        }
    }

    function makeHistoryRow(item) {
        const li = MelinkApi.el('li', 'history-row');

        const left = MelinkApi.el('div', 'history-left');
        left.appendChild(MelinkApi.el('span', 'card-title', (item.amount || 0).toLocaleString('ko-KR') + '원'));
        left.appendChild(MelinkApi.el('span', 'card-meta', MelinkApi.formatDate(item.approvedAt || item.createdAt)));
        li.appendChild(left);

        const isFail = item.status !== 'SUCCESS';
        li.appendChild(MelinkApi.el('span', 'history-status' + (isFail ? ' is-fail' : ''),
            isFail ? text.statusFailed : text.statusSuccess));

        if (isFail && item.failReason) {
            li.appendChild(MelinkApi.el('span', 'card-meta history-fail-reason', item.failReason));
        }
        return li;
    }

    async function loadHistory() {
        try {
            const items = await MelinkApi.get('/api/payments/history');
            if (!items.length) {
                historyEmpty.classList.remove('hidden');
                return;
            }
            historyEmpty.classList.add('hidden');
            historyList.replaceChildren(...items.map(makeHistoryRow));
        } catch {
            historyEmpty.classList.remove('hidden');
        }
    }

    loadStatus();
    loadHistory();
})();
