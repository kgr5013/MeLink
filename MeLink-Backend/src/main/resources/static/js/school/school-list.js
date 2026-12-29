// 학교 검색 화면
document.addEventListener('DOMContentLoaded', () => {
    const PAGE_SIZE = 10;
    const form = document.getElementById('searchForm');
    const keywordInput = document.getElementById('keyword');
    const list = document.getElementById('schoolList');
    const emptyMessage = document.getElementById('emptyMessage');
    const moreButton = document.getElementById('moreButton');

    let page = 0;
    let keyword = '';

    async function loadSchools() {
        const url = '/api/schools?keyword=' + encodeURIComponent(keyword)
            + '&page=' + page + '&size=' + PAGE_SIZE;
        try {
            const schools = await MelinkApi.get(url);
            schools.forEach(school => list.appendChild(makeSchoolCard(school)));
            emptyMessage.classList.toggle('hidden', list.children.length > 0);
            // 받아온 개수가 PAGE_SIZE보다 적으면 마지막 페이지
            moreButton.classList.toggle('hidden', schools.length < PAGE_SIZE);
        } catch (e) {
            alert(e.message);
        }
    }

    function makeSchoolCard(school) {
        const li = MelinkApi.el('li', 'card');
        const link = MelinkApi.el('a');
        link.href = '/schools/' + school.schoolId;

        const title = MelinkApi.el('div', 'card-title', school.schoolName);
        if (school.followed) {
            title.appendChild(MelinkApi.el('span', 'tag', '✓'));
        }
        link.appendChild(title);
        link.appendChild(MelinkApi.el('div', 'card-meta',
            (school.address || '') + ' · 👥 ' + school.followerCount));

        li.appendChild(link);
        return li;
    }

    form.addEventListener('submit', (event) => {
        event.preventDefault();
        keyword = keywordInput.value.trim();
        page = 0;
        list.innerHTML = '';
        loadSchools();
    });

    moreButton.addEventListener('click', () => {
        page++;
        loadSchools();
    });

    // 메인에서 넘어온 검색어(/schools?keyword=...)가 있으면 그 결과, 없으면 전체 목록
    keyword = (new URLSearchParams(location.search).get('keyword') || '').trim();
    keywordInput.value = keyword;
    loadSchools();
});
