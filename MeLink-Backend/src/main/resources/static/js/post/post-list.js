// 게시글 목록 화면
document.addEventListener('DOMContentLoaded', () => {
    const PAGE_SIZE = 10;
    const schoolId = document.getElementById('postList').dataset.schoolId || '';
    const cards = document.getElementById('postCards');
    const emptyMessage = document.getElementById('emptyMessage');
    const moreButton = document.getElementById('moreButton');

    let page = 0;

    // 한 학교 게시판이면 제목을 "OO초등학교 게시판"으로
    async function loadSchoolName() {
        if (!schoolId) return;
        try {
            const school = await MelinkApi.get('/api/schools/' + schoolId);
            document.getElementById('boardTitle').textContent = school.schoolName;
        } catch (e) {
            // 제목만 못 바꾸는 거라 무시
        }
    }

    async function loadPosts() {
        let url = '/api/posts?page=' + page + '&size=' + PAGE_SIZE;
        if (schoolId) url += '&schoolId=' + schoolId;
        try {
            const posts = await MelinkApi.get(url);
            posts.forEach(post => cards.appendChild(makePostCard(post)));
            emptyMessage.classList.toggle('hidden', cards.children.length > 0);
            moreButton.classList.toggle('hidden', posts.length < PAGE_SIZE);
        } catch (e) {
            if (e.status === 401) {
                alert('로그인이 필요해요.');
            } else {
                alert(e.message);
            }
        }
    }

    function makePostCard(post) {
        const li = MelinkApi.el('li', 'card');
        const link = MelinkApi.el('a');
        link.href = '/posts/' + post.postId;

        link.appendChild(MelinkApi.el('div', 'card-title', post.title));
        link.appendChild(MelinkApi.el('div', 'card-meta',
            post.schoolName + ' · ' + post.authorNickname + ' · ' + MelinkApi.formatDate(post.createdAt)));

        const counts = MelinkApi.el('div', 'post-counts');
        counts.appendChild(MelinkApi.el('span', post.liked ? 'liked' : '', '♥ ' + post.likeCount));
        counts.appendChild(MelinkApi.el('span', '', '💬 ' + post.commentCount));
        link.appendChild(counts);

        li.appendChild(link);
        return li;
    }

    moreButton.addEventListener('click', () => {
        page++;
        loadPosts();
    });

    loadSchoolName();
    loadPosts();
});
