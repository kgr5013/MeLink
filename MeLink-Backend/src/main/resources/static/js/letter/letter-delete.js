// 가정통신문 상세 화면: 내가 사진으로 올린 통신문이면 삭제 버튼을 보여 준다.
document.addEventListener('DOMContentLoaded', async () => {
    const uploadUrl = '/api/letters/uploads/' + document.getElementById('letterDetail').dataset.noticeId;
    const box = document.getElementById('myUploadBox');
    const button = document.getElementById('deleteButton');

    button.addEventListener('click', async () => {
        if (!confirm(box.dataset.confirm)) return;
        button.disabled = true;
        try {
            await MelinkApi.remove(uploadUrl);
            location.replace('/letters'); // 뒤로 가기로 지운 글에 돌아오지 않게 한다.
        } catch (e) {
            alert(e.message);
            button.disabled = false;
        }
    });

    try {
        box.classList.toggle('hidden', !await MelinkApi.get(uploadUrl + '/mine'));
    } catch (e) {
        // 확인하지 못하면 버튼을 숨긴 채로 둔다. 통신문은 그대로 볼 수 있다.
    }
});
