// 글쓰기 · 글 수정 화면 (같은 화면을 같이 쓴다)
document.addEventListener('DOMContentLoaded', () => {
    const section = document.getElementById('postForm');
    const postId = section.dataset.postId || '';
    const schoolId = section.dataset.schoolId || '';
    const isEdit = postId !== '';

    const form = document.getElementById('form');
    const schoolField = document.getElementById('schoolField');
    const schoolSelect = document.getElementById('schoolSelect');
    const titleInput = document.getElementById('title');
    const contentInput = document.getElementById('content');
    const submitButton = document.getElementById('submitButton');

    // 새 글: 내가 팔로우한 학교만 고를 수 있다
    async function loadMySchools() {
        try {
            const follows = await MelinkApi.get('/api/school-follows');
            if (follows.length === 0) {
                alert('먼저 학교를 팔로우해 주세요.');
                location.href = '/schools';
                return;
            }
            follows.forEach(follow => {
                const option = MelinkApi.el('option', '', follow.schoolName);
                option.value = follow.schoolId;
                schoolSelect.appendChild(option);
            });
            // 학교 게시판에서 들어왔으면 그 학교를 미리 선택
            if (schoolId) schoolSelect.value = schoolId;
        } catch (e) {
            alert(e.status === 401 ? '로그인이 필요해요.' : e.message);
        }
    }

    // 수정: 원래 글 내용 채우기
    async function loadPost() {
        try {
            const post = await MelinkApi.get('/api/posts/' + postId);
            if (!post.mine) {
                alert('내 글만 수정할 수 있어요.');
                location.href = '/posts/' + postId;
                return;
            }
            titleInput.value = post.title;
            contentInput.value = post.content;
        } catch (e) {
            alert(e.message);
        }
    }

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        const title = titleInput.value.trim();
        const content = contentInput.value.trim();
        if (!title || !content) {
            alert('제목과 내용을 입력해 주세요.');
            return;
        }

        submitButton.disabled = true;
        try {
            if (isEdit) {
                await MelinkApi.patch('/api/posts/' + postId, { title: title, content: content });
                location.href = '/posts/' + postId;
            } else {
                const newPostId = await MelinkApi.post('/api/posts', {
                    schoolId: Number(schoolSelect.value),
                    title: title,
                    content: content
                });
                location.href = '/posts/' + newPostId;
            }
        } catch (e) {
            alert(e.message);
            submitButton.disabled = false;
        }
    });

    document.getElementById('cancelButton').addEventListener('click', () => history.back());

    if (isEdit) {
        schoolField.classList.add('hidden');
        schoolSelect.required = false;
        loadPost();
    } else {
        loadMySchools();
    }
});
