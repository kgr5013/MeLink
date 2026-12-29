// 홈 피드 화면
document.addEventListener('DOMContentLoaded', () => {
    const PAGE_SIZE = 10;
    // ⚠ 아직 안 만든 화면 주소. 담당자가 만든 주소로 바꾸기
    const NOTICE_DETAIL_URL = '/letters/';   // 가정통신문·알림장 상세
    const MEAL_URL = '/meals';               // 급식
    const TASK_URL = '/tasks';               // 할 일

    const cards = document.getElementById('feedCards');
    const SUMMARY_LABEL = cards.dataset.lang === 'vi' ? 'Tóm tắt: ' : '요약: ';
    const emptyMessage = document.getElementById('emptyMessage');
    const moreButton = document.getElementById('moreButton');
    const tabs = document.querySelectorAll('.feed-tab');
    const sortSelect = document.getElementById('sortSelect');

    let type = 'ALL';
    let sort = 'LATEST';
    let page = 0;

    // ===== 왼쪽 피드 =====
    async function loadFeed() {
        try {
            const url = '/api/feed?type=' + type + '&sort=' + sort + '&page=' + page + '&size=' + PAGE_SIZE;
            const feed = await MelinkApi.get(url);
            if (!feed.following) {
                document.getElementById('noFollowGuide').classList.remove('hidden');
                document.getElementById('feedBody').classList.add('hidden');
                return;
            }
            feed.items.forEach(item => cards.appendChild(makeCard(item)));
            emptyMessage.classList.toggle('hidden', cards.children.length > 0);
            moreButton.classList.toggle('hidden', feed.items.length < PAGE_SIZE);
        } catch (e) {
            alert(e.status === 401 ? '로그인이 필요해요.' : e.message);
        }
    }

    function makeCard(item) {
        if (item.itemType === 'POST') return makePostCard(item);
        if (item.itemType === 'MEAL') return makeMealCard(item);
        return makeNoticeCard(item);
    }

    // 가정통신문 · 알림장 카드
    function makeNoticeCard(item) {
        const { li, link } = cardShell(NOTICE_DETAIL_URL + item.itemId);

        const head = MelinkApi.el('div', 'feed-card-head');
        head.appendChild(MelinkApi.el('span', 'fbadge fbadge-soft', item.itemType === 'DIARY' ? '알림장' : '가정통신문'));
        if (item.replyRequired) head.appendChild(MelinkApi.el('span', 'fbadge fbadge-orange', '회신 필요'));
        if (item.dueDate) head.appendChild(MelinkApi.el('span', 'fbadge fbadge-yellow', dDay(item.dueDate)));
        if (item.category) head.appendChild(MelinkApi.el('span', 'fbadge fbadge-line',
            cards.dataset[item.category.toLowerCase()] || item.category));
        link.appendChild(head);

        link.appendChild(MelinkApi.el('div', 'feed-card-title', item.title));
        if (item.summary) {
            link.appendChild(MelinkApi.el('div', 'feed-card-row', SUMMARY_LABEL + item.summary));
        }
        link.appendChild(MelinkApi.el('div', 'feed-card-foot',
            item.schoolName + ' · ' + timeAgo(item.createdAt)));
        return li;
    }

    // 급식 카드
    function makeMealCard(item) {
        const { li, link } = cardShell(MEAL_URL);
        const head = MelinkApi.el('div', 'feed-card-head');
        head.appendChild(MelinkApi.el('span', 'fbadge fbadge-soft', '급식'));
        link.appendChild(head);
        link.appendChild(MelinkApi.el('div', 'feed-card-title', item.title));
        if (item.summary) link.appendChild(MelinkApi.el('div', 'feed-card-row', item.summary));
        link.appendChild(MelinkApi.el('div', 'feed-card-foot', item.schoolName));
        return li;
    }

    // 학부모 게시글 카드
    function makePostCard(item) {
        const { li, link } = cardShell('/posts/' + item.itemId);

        let meta = item.authorNickname;
        if (item.authorGrade) meta += ' · ' + item.authorGrade + '학년';
        meta += ' · ' + timeAgo(item.createdAt);
        link.appendChild(MelinkApi.el('div', 'feed-card-meta', meta));

        link.appendChild(MelinkApi.el('div', 'feed-card-title feed-card-row', item.title));
        if (item.summary) link.appendChild(MelinkApi.el('div', 'feed-card-preview', item.summary));

        link.appendChild(MelinkApi.el('div', 'feed-card-foot',
            '♡ ' + item.likeCount + '   댓글 ' + item.commentCount + '   · ' + item.schoolName));
        return li;
    }

    function cardShell(href) {
        const li = MelinkApi.el('li', 'feed-card');
        const link = MelinkApi.el('a');
        link.href = href;
        li.appendChild(link);
        return { li, link };
    }

    // ===== 상단 할 일 + 오른쪽 사이드 =====
    async function loadSide() {
        try {
            const side = await MelinkApi.get('/api/feed/side');
            renderTasks(side.urgentTasks);
            renderMeal(side.todayMeal, side.todayMealItems);
            renderSchools(side.schools, side.premium);
        } catch (e) {
            // 사이드만 안 보이는 거라 무시
        }
    }

    function renderTasks(tasks) {
        if (!tasks || tasks.length === 0) return;
        const list = document.getElementById('taskList');
        tasks.forEach(task => {
            const li = MelinkApi.el('li');
            const link = MelinkApi.el('a', 'task-item');
            link.href = TASK_URL;
            link.appendChild(MelinkApi.el('span', 'fbadge fbadge-orange', dDay(task.dueDate)));
            link.appendChild(MelinkApi.el('span', '', task.taskTitle));
            li.appendChild(link);
            list.appendChild(li);
        });
        document.getElementById('taskBox').classList.remove('hidden');
    }

    function renderMeal(meal, items) {
        const list = document.getElementById('mealList');
        if (!meal || meal.noMeal || items.length === 0) {
            document.getElementById('mealEmpty').classList.remove('hidden');
            return;
        }
        items.forEach(menu => {
            const li = MelinkApi.el('li', 'meal-item');
            const name = MelinkApi.el('div', 'meal-name', menu.menuNameKo);
            if (menu.allergyNumbers) name.appendChild(MelinkApi.el('span', 'meal-allergy', ' ' + menu.allergyNumbers));
            li.appendChild(name);
            if (menu.menuNameVi) li.appendChild(MelinkApi.el('div', 'meal-vi', menu.menuNameVi));
            list.appendChild(li);
        });
    }

    function renderSchools(schools, premium) {
        const list = document.getElementById('schoolList');
        let representativeId = null;
        schools.forEach(school => {
            if (school.representative && representativeId === null) representativeId = school.schoolId;
            const li = MelinkApi.el('li');
            const link = MelinkApi.el('a', 'side-school');
            link.href = '/schools/' + school.schoolId;
            link.appendChild(MelinkApi.el('span', '', school.schoolName + ' · 팔로워 ' + school.followerCount));
            if (school.representative) link.appendChild(MelinkApi.el('span', 'fbadge fbadge-line', '대표'));
            li.appendChild(link);
            list.appendChild(li);
        });

        if (premium) {
            document.getElementById('planBadge').textContent = '유료';
            document.getElementById('planText').textContent = '학교 여러 곳 팔로우 · 정리문 전체 보기';
        }
        // 글쓰기는 대표 학교 게시판으로
        if (representativeId !== null) {
            document.getElementById('writeButton').href = '/posts/new?schoolId=' + representativeId;
        }
    }

    // ===== 날짜 도우미 =====
    // "2026-12-24" → "D-1" / 오늘이면 "D-Day"
    function dDay(dateText) {
        const today = new Date();
        today.setHours(0, 0, 0, 0);
        const due = new Date(dateText + 'T00:00:00');
        const days = Math.round((due - today) / 86400000);
        if (days < 0) return cards.dataset.lang === 'vi' ? 'Đã hết hạn' : '마감 지남';
        return days === 0 ? 'D-Day' : 'D-' + days;
    }

    // "10분 전", "3시간 전", "2일 전", 일주일 넘으면 날짜
    function timeAgo(value) {
        const minutes = Math.floor((Date.now() - new Date(value).getTime()) / 60000);
        if (minutes < 1) return '방금 전';
        if (minutes < 60) return minutes + '분 전';
        const hours = Math.floor(minutes / 60);
        if (hours < 24) return hours + '시간 전';
        const days = Math.floor(hours / 24);
        if (days < 7) return days + '일 전';
        return MelinkApi.formatDate(value).substring(0, 10);
    }

    // ===== 탭 · 정렬 · 더보기 =====
    function reload() {
        page = 0;
        cards.innerHTML = '';
        loadFeed();
    }

    tabs.forEach(tab => tab.addEventListener('click', () => {
        tabs.forEach(t => t.classList.remove('is-active'));
        tab.classList.add('is-active');
        type = tab.dataset.type;
        reload();
    }));

    sortSelect.addEventListener('change', () => {
        sort = sortSelect.value;
        reload();
    });

    moreButton.addEventListener('click', () => {
        page++;
        loadFeed();
    });

    loadSide();
    loadFeed();
});