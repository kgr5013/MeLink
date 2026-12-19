// 학교·게시판 화면에서 쓰는 API 호출 도우미
// 응답이 { success, message, data } 모양이라고 보고 data만 꺼내 준다.
const MelinkApi = (() => {

    async function request(method, url, body) {
        const headers = {};
        if (body !== undefined) {
            headers['Content-Type'] = 'application/json';
        }
        // ⚠ 로컬 테스트용: 브라우저 콘솔에서 localStorage.setItem('testMemberId', '2') 하면 2번 회원으로 요청
        // 로그인(JWT) 붙으면 이 부분을 토큰 헤더로 바꾸기
        const testMemberId = localStorage.getItem('testMemberId');
        if (testMemberId) {
            headers['X-Test-Member-Id'] = testMemberId;
        }

        const response = await fetch(url, {
            method: method,
            headers: headers,
            body: body === undefined ? undefined : JSON.stringify(body)
        });

        let json = null;
        try {
            json = await response.json();
        } catch (e) {
            // 응답 본문이 없을 때
        }

        if (!response.ok) {
            const error = new Error((json && json.message) || '요청을 처리하지 못했어요.');
            error.status = response.status;
            throw error;
        }
        return json ? json.data : null;
    }

    // 태그 만들기. 글자는 textContent로 넣어서 HTML 태그가 들어간 글이 실행되지 않게 한다.
    function el(tag, className, text) {
        const element = document.createElement(tag);
        if (className) element.className = className;
        if (text !== undefined && text !== null) element.textContent = text;
        return element;
    }

    // "2026-12-18T14:20:00" → "2026-12-18 14:20"
    function formatDate(value) {
        if (!value) return '';
        return String(value).replace('T', ' ').substring(0, 16);
    }

    return {
        get: (url) => request('GET', url),
        post: (url, body) => request('POST', url, body === undefined ? {} : body),
        patch: (url, body) => request('PATCH', url, body === undefined ? {} : body),
        remove: (url) => request('DELETE', url),
        el: el,
        formatDate: formatDate
    };
})();
