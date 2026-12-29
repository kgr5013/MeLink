// ===== 언어 스위치 (KO / VI) =====
document.addEventListener('click', async function (e) {
    const link = e.target.closest('.lang-switch a');
    if (!link) return;

    e.preventDefault();
    const sw = link.closest('.lang-switch');
    const toVi = link.classList.contains('lang-vi');
    const authenticated = sw.dataset.authenticated === 'true';
    const language = toVi ? 'vi' : 'ko';

    if (sw.dataset.pending || sw.classList.contains('is-vi') === toVi) return;
    sw.dataset.pending = 'true';

    if (authenticated) {
        try {
            const response = await fetch('/api/members/me/language', {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ language })
            });
            if (!response.ok || response.redirected) throw new Error('Language update failed');
        } catch {
            delete sw.dataset.pending;
            alert(sw.classList.contains('is-vi')
                ? 'Không thể lưu cài đặt ngôn ngữ. Vui lòng thử lại.'
                : '언어 설정을 저장하지 못했습니다. 다시 시도해 주세요.');
            return;
        }
    }

    sw.classList.toggle('is-vi', toVi);   // 손잡이 이동
    setTimeout(function () {
        delete sw.dataset.pending;
        location.href = link.href;        // 0.25초 뒤 이동
    }, 250);
});

/* ===== CSRF 토큰 자동 첨부 =====
 * 같은 서버로 보내는 POST·PUT·PATCH·DELETE fetch에 CSRF 헤더를 자동으로 붙임
 * 토큰 값은 layout의 <meta name="_csrf">, <meta name="_csrf_header">에서 읽음
 */
(function () {
    const token = document.querySelector('meta[name="_csrf"]')?.content;
    const headerName = document.querySelector('meta[name="_csrf_header"]')?.content;
    if (!token || !headerName) return;

    const originalFetch = window.fetch;

    window.fetch = function (input, init = {}) {
        const isRequest = input instanceof Request;
        const method = (init.method || (isRequest ? input.method : 'GET')).toUpperCase();
        const url = new URL(isRequest ? input.url : input, location.href);
        const needsToken = url.origin === location.origin
            && !['GET', 'HEAD', 'OPTIONS'].includes(method);

        if (needsToken) {
            const headers = new Headers(init.headers || (isRequest ? input.headers : undefined));
            if (!headers.has(headerName)) {
                headers.set(headerName, token);
            }
            init = { ...init, headers };
        }
        return originalFetch.call(this, input, init);
    };
})();
