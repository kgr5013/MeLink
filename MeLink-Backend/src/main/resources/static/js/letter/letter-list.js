// 가정통신문 목록 화면: 카테고리·정렬을 바꾸면 목록을 다시 불러온다.
document.addEventListener('DOMContentLoaded', () => {
    const PAGE_SIZE = 20; // LetterServiceImpl의 PAGE_SIZE와 같은 값

    const root = document.getElementById('letterListPage');
    const cards = document.getElementById('letterCards');
    const emptyMessage = document.getElementById('emptyMessage');
    const errorMessage = document.getElementById('errorMessage');
    const moreButton = document.getElementById('moreButton');
    const sortSelect = document.getElementById('sortSelect');
    const tabs = document.querySelectorAll('.feed-tab');

    let category = '';
    let page = 0;
    let requestNo = 0; // 탭을 빠르게 바꿨을 때 늦게 온 응답을 버리기 위한 번호

    // 화면 언어의 글을 고르고, 없으면 다른 언어로 보여 준다.
    const pick = (ko, vi) => root.dataset.lang === 'vi' ? (vi || ko) : (ko || vi);

    async function loadLetters() {
        const myNo = ++requestNo;
        errorMessage.classList.add('hidden');
        moreButton.disabled = true;
        try {
            const query = new URLSearchParams({ sort: sortSelect.value, page: page });
            if (category) query.set('category', category);
            const letters = await MelinkApi.get('/api/letters?' + query);
            if (myNo !== requestNo) return;

            if (page === 0) cards.replaceChildren();
            letters.forEach(letter => cards.appendChild(makeCard(letter)));
            emptyMessage.classList.toggle('hidden', cards.children.length > 0);
            moreButton.classList.toggle('hidden', letters.length < PAGE_SIZE);
            page++;
        } catch (e) {
            if (myNo !== requestNo) return;
            if (page === 0) {
                cards.replaceChildren();
                emptyMessage.classList.add('hidden');
                moreButton.classList.add('hidden');
            }
            errorMessage.textContent = e.message;
            errorMessage.classList.remove('hidden');
        } finally {
            if (myNo === requestNo) moreButton.disabled = false;
        }
    }

    // ===== 카드 =====
    function makeCard(letter) {
        const li = MelinkApi.el('li', 'feed-card');
        const link = MelinkApi.el('a');
        link.href = '/letters/' + letter.noticeId;

        const head = MelinkApi.el('div', 'feed-card-head');
        const badge = (style, text) => head.appendChild(MelinkApi.el('span', 'fbadge ' + style, text));
        if (letter.noticeType !== 'LETTER') badge('fbadge-line', root.dataset.diary);
        if (letter.processingStatus === 'FAILED') {
            badge('fbadge-line', root.dataset.failed);
        } else if (letter.processingStatus !== 'COMPLETED') {
            badge('fbadge-line', root.dataset.pending);
        }
        if (letter.category) badge('fbadge-soft', categoryName(letter.category));
        if (letter.replyRequired) badge('fbadge-orange', root.dataset.replyRequired);
        if (letter.dueDate) badge('fbadge-yellow', dDay(letter.dueDate));
        if (head.children.length) link.appendChild(head);

        link.appendChild(MelinkApi.el('div', 'feed-card-title', pick(letter.title, letter.titleVi)));
        const summary = pick(letter.summaryKo, letter.summaryVi);
        if (summary) link.appendChild(MelinkApi.el('div', 'feed-card-row', summary));
        link.appendChild(MelinkApi.el('div', 'feed-card-foot',
            [letter.schoolName, formatDay(letter.publishedAt)].filter(Boolean).join(' · ')));

        li.appendChild(link);
        return li;
    }

    // APPLICATION → 필터 버튼에 적힌 이름(신청 / Đăng ký)
    function categoryName(value) {
        const tab = document.querySelector('.feed-tab[data-category="' + value + '"]');
        return tab ? tab.textContent : value;
    }

    // ===== 날짜 =====
    // "2026-10-01T23:59:00" → "2026-10-01"
    function formatDay(value) {
        return value ? String(value).substring(0, 10) : '';
    }

    function dDay(value) {
        const [year, month, day] = formatDay(value).split('-').map(Number);
        const today = new Date();
        const days = Math.round((new Date(year, month - 1, day)
            - new Date(today.getFullYear(), today.getMonth(), today.getDate())) / 86400000);
        if (days < 0) return root.dataset.duePassed;
        return days === 0 ? 'D-Day' : 'D-' + days;
    }

    // ===== 필터 · 정렬 · 더 보기 =====
    function reload() {
        page = 0;
        loadLetters();
    }

    tabs.forEach(tab => tab.addEventListener('click', () => {
        tabs.forEach(other => other.classList.remove('is-active'));
        tab.classList.add('is-active');
        category = tab.dataset.category;
        reload();
    }));
    sortSelect.addEventListener('change', reload);
    moreButton.addEventListener('click', loadLetters);

    loadLetters();
});
