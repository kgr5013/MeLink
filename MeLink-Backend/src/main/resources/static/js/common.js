// ===== 언어 스위치 (KO / VI) =====
document.addEventListener('click', function (e) {
    const link = e.target.closest('.lang-switch a');
    if (!link) return;

    e.preventDefault();
    const sw = link.closest('.lang-switch');
    const toVi = link.classList.contains('lang-vi');

    if (sw.classList.contains('is-vi') === toVi) return;

    sw.classList.toggle('is-vi', toVi);   // 손잡이 이동
    setTimeout(function () {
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