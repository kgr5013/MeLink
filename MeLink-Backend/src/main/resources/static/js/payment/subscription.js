// 요금제 비교·구독 신청 화면 (WBS-PAYMENT-001, -003)
(() => {
    const root = document.querySelector('#subscription-page');
    const text = root.dataset;
    const authenticated = text.authenticated === 'true';
    const ctaArea = root.querySelector('#subscribe-cta');
    const status = root.querySelector('#subscribe-status');
    const ORDER_ID_KEY = 'melink-pending-order-id';

    function renderLoginCta() {
        const link = document.createElement('a');
        link.className = 'btn-dark btn-subscribe';
        link.href = '/login?next=' + encodeURIComponent('/subscription');
        link.textContent = text.loginCta;
        ctaArea.replaceChildren(link);
    }

    function renderSubscribeCta() {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'btn-dark btn-subscribe';
        button.textContent = text.subscribeCta;
        button.onclick = startSubscribe;
        ctaArea.replaceChildren(button);
    }

    function renderAlreadyPremium() {
        const link = document.createElement('a');
        link.className = 'plan-manage-link';
        link.href = '/mypage/subscription';
        link.textContent = text.manageLink;
        ctaArea.replaceChildren(MelinkApi.el('p', 'plan-current', text.alreadyPremium), link);
    }

    // 토스 카드 등록창 호출 (WBS-PAYMENT-003)
    async function startSubscribe(event) {
        const button = event.currentTarget;
        button.disabled = true;
        status.textContent = text.loading;
        try {
            // 1) 서버에서 orderId·customerKey 발급받기
            const order = await MelinkApi.post('/api/payments/order');
            // successUrl로 돌아왔을 때도 orderId가 필요해서 세션에 잠깐 저장해둔다
            sessionStorage.setItem(ORDER_ID_KEY, order.orderId);

            // 2) 토스 카드 등록창 열기 (성공하면 페이지를 떠나서 successUrl로 리다이렉트됨)
            const tossPayments = TossPayments(text.tossClientKey);
            const payment = tossPayments.payment({customerKey: order.customerKey});
            await payment.requestBillingAuth({
                method: 'CARD',
                successUrl: location.origin + '/subscription/success',
                failUrl: location.origin + '/subscription/fail'
            });
        } catch (error) {
            status.textContent = error.status === 409 ? text.alreadySubscribed : text.fail;
            button.disabled = false;
        }
    }

    async function init() {
        if (!authenticated) {
            renderLoginCta();
            return;
        }
        try {
            const current = await MelinkApi.get('/api/payments/subscription');
            if (current.subscribed) {
                renderAlreadyPremium();
            } else {
                renderSubscribeCta();
            }
        } catch {
            renderSubscribeCta();
        }
    }

    init();
})();
