// 쪽지 보내기 창 (fragments/message-compose.html과 짝)
// 사용법: MessageCompose.open({ receiverId: 5, receiverName: '란엄마', schoolId: 1 })
const MessageCompose = (() => {
    let target = null;

    function open(newTarget) {
        target = newTarget;
        document.getElementById('messageReceiver').textContent = target.receiverName;
        document.getElementById('messageContent').value = '';
        showError('');
        document.getElementById('messageDialog').showModal();
        document.getElementById('messageContent').focus();
    }

    function showError(text) {
        const error = document.getElementById('messageError');
        error.textContent = text;
        error.classList.toggle('hidden', !text);
    }

    document.addEventListener('DOMContentLoaded', () => {
        const dialog = document.getElementById('messageDialog');
        const input = document.getElementById('messageContent');
        const submitButton = document.getElementById('messageSubmit');

        document.getElementById('messageCancel').addEventListener('click', () => dialog.close());

        document.getElementById('messageForm').addEventListener('submit', async (event) => {
            event.preventDefault();
            const content = input.value.trim();
            if (!content) {
                showError('내용을 입력해 주세요.');
                return;
            }
            submitButton.disabled = true;
            showError('');
            try {
                await MelinkApi.post('/api/messages', {
                    receiverId: target.receiverId,
                    schoolId: target.schoolId,
                    content: content
                });
                dialog.close();
                alert('쪽지를 보냈어요. 쪽지함에서 볼 수 있어요.');
            } catch (e) {
                // 실패하면 쓰던 내용을 그대로 두고 이유를 보여 준다
                showError(e.status === 401 ? '로그인이 필요해요.' : e.message);
            } finally {
                submitButton.disabled = false;
            }
        });
    });

    return { open: open };
})();