// 학교 상세 화면: 학교 정보 + 팔로우 버튼 + 팔로워 목록
document.addEventListener('DOMContentLoaded', () => {
    const schoolId = document.getElementById('schoolDetail').dataset.schoolId;
    const followButton = document.getElementById('followButton');
    const followerCount = document.getElementById('followerCount');
    const followerList = document.getElementById('followerList');
    const followerEmpty = document.getElementById('followerEmpty');
    const moreButton = document.getElementById('moreButton');

    let followed = false;
    let followerPage = 0;

    async function loadSchool() {
        try {
            const school = await MelinkApi.get('/api/schools/' + schoolId);
            document.getElementById('schoolName').textContent = school.schoolName;
            document.getElementById('schoolAddress').textContent = school.address || '';
            followerCount.textContent = school.followerCount;
            followed = school.followed;
            showFollowButton();
        } catch (e) {
            alert(e.message);
        }
    }

    function showFollowButton() {
        followButton.textContent = followed ? '팔로우 취소' : '팔로우';
        followButton.classList.toggle('btn-primary', !followed);
        followButton.classList.remove('hidden');
    }

    async function loadFollowers() {
        try {
            const followers = await MelinkApi.get('/api/schools/' + schoolId + '/followers?page=' + followerPage);
            followers.forEach(follower => {
                const li = MelinkApi.el('li', 'card');
                li.appendChild(MelinkApi.el('span', 'card-title', follower.nickname));
                followerList.appendChild(li);
            });
            followerEmpty.classList.toggle('hidden', followerList.children.length > 0);
            // 한 페이지 크기를 모르니, 빈 페이지가 오면 버튼을 숨긴다
            moreButton.classList.toggle('hidden', followers.length === 0);
        } catch (e) {
            alert(e.message);
        }
    }

    // 팔로워 목록을 처음부터 다시
    function reloadFollowers() {
        followerPage = 0;
        followerList.innerHTML = '';
        loadFollowers();
    }

    followButton.addEventListener('click', async () => {
        followButton.disabled = true;
        try {
            if (followed) {
                if (!confirm('팔로우를 취소할까요?')) return;
                await MelinkApi.remove('/api/school-follows/' + schoolId);
            } else {
                await MelinkApi.post('/api/school-follows', { schoolId: Number(schoolId) });
            }
            await loadSchool();
            reloadFollowers();
        } catch (e) {
            if (e.status === 401) {
                alert('로그인이 필요해요.');
            } else if (e.status === 403) {
                // 무료 회원 1곳 제한(PAID_ONLY): 다른 화면들(할 일, 가정통신문)과 같은 패턴으로
                // 날것 alert 대신 구독 안내 박스를 보여 준다.
                followButton.classList.add('hidden');
                document.getElementById('followLocked').classList.remove('hidden');
            } else {
                alert(e.message);
            }
        } finally {
            followButton.disabled = false;
        }
    });

    moreButton.addEventListener('click', () => {
        followerPage++;
        loadFollowers();
    });

    loadSchool();
    loadFollowers();
});
