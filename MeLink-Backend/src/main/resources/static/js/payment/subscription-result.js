// 토스 카드 등록창에서 돌아온 뒤 결과 화면 (WBS-PAYMENT-006)
(() => {
    const root = document.querySelector('#subscription-result');
    const text = root.dataset;
    const title = root.querySelector('#result-title');
    const desc = root.querySelector('#result-desc');
    const home = root.querySelector('#result-home');
    const retry = root.querySelector('#result-retry');
    const ORDER_ID_KEY = 'melink-pending-order-id';

    function show(isSuccess, message) {
        title.textContent = isSuccess ? text.successTitle : text.failTitle;
        desc.textContent = message || (isSuccess ? text.successDesc : text.failDesc);
        home.textContent = text.goHome;
        home.hidden = false;
        retry.hidden = isSuccess;
    }

    // successUrl로 돌아온 경우: authKey·customerKey를 받아서 서버에 결제 승인을 요청한다
    async function confirmBilling() {
        title.textContent = text.processing;
        const params = new URLSearchParams(location.search);
        const authKey = params.get('authKey');
        const customerKey = params.get('customerKey');
        const orderId = sessionStorage.getItem(ORDER_ID_KEY);

        if (!authKey || !customerKey || !orderId) {
            show(false, text.failDesc);
            return;
        }

        try {
            const result = await MelinkApi.post('/api/payments/billing/confirm', {authKey, customerKey, orderId});
            sessionStorage.removeItem(ORDER_ID_KEY);
            // result.success는 결제 성공 여부 (실패해도 HTTP 200으로 오고, success 필드로만 구분됨)
            show(result.success, result.message);
        } catch (error) {
            show(false, error.message || text.failDesc);
        }
    }

    // failUrl로 돌아온 경우: 토스 쪽에서 이미 취소·실패 처리된 거라 서버 호출 없이 바로 안내만
    function showFail() {
        show(false, text.failDesc);
    }

    if (root.dataset.mode === 'success') {
        confirmBilling();
    } else {
        showFail();
    }
})();
