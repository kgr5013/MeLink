(() => {
    const root = document.querySelector('#manage-page');
    const text = root.dataset;
    const statusCard = root.querySelector('#statusCard');
    const historyList = root.querySelector('#historyList');
    const historyEmpty = root.querySelector('#historyEmpty');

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

    function renderPaid(info) {
        const wrap = MelinkApi.el('div', 'manage-status-body');
        wrap.appendChild(MelinkApi.el('p', 'card-title', text.paidTitle));

        if (info.cardCompany) {
            const cardLine = text.cardInfo
                .replace('{0}', info.cardCompany)
                .replace('{1}', info.cardNumberMasked || '');
            wrap.appendChild(MelinkApi.el('p', 'card-meta', cardLine));
        }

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
