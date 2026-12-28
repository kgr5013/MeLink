// 신고 창 (fragments/report-dialog.html과 짝)
// 사용법: ReportDialog.open('POST', 12)
// 대상: POST(게시글), COMMENT(댓글), MESSAGE(쪽지), NOTICE(가정통신문 정리 오류), MEAL_ITEM(메뉴 설명 오류)
const ReportDialog = (() => {
    const ERROR_TYPES = ['NOTICE', 'MEAL_ITEM'];
    let target = null;

    function open(targetType, targetId) {
        target = { targetType: targetType, targetId: targetId };
        document.getElementById('reportForm').reset();
        const isError = ERROR_TYPES.includes(targetType);
        document.getElementById('contentReasons').classList.toggle('hidden', isError);
        document.getElementById('errorReasons').classList.toggle('hidden', !isError);
        showError('');
        document.getElementById('reportDialog').showModal();
    }

    function showError(text) {
        const error = document.getElementById('reportError');
        error.textContent = text;
        error.classList.toggle('hidden', !text);
    }

    // 화면 아래에 잠깐 떴다 사라지는 안내
    function showToast(text) {
        const toast = MelinkApi.el('div', 'toast', text);
        toast.setAttribute('role', 'status');
        document.body.appendChild(toast);
        setTimeout(() => toast.remove(), 3000);
    }

    document.addEventListener('DOMContentLoaded', () => {
        const dialog = document.getElementById('reportDialog');
        const submitButton = document.getElementById('reportSubmit');

        document.getElementById('reportCancel').addEventListener('click', () => dialog.close());

        document.getElementById('reportForm').addEventListener('submit', async (event) => {
            event.preventDefault();
            const reason = dialog.querySelector('input[name="reportReason"]:checked');
            if (!reason) {
                showError(dialog.dataset.emptyText);
                return;
            }
            submitButton.disabled = true;
            showError('');
            try {
                await MelinkApi.post('/api/reports', {
                    targetType: target.targetType,
                    targetId: target.targetId,
                    reason: reason.value,
                    content: document.getElementById('reportContent').value
                });
                dialog.close();
                showToast(dialog.dataset.doneText);
            } catch (e) {
                showError(e.status === 401 ? dialog.dataset.loginText : e.message);
            } finally {
                submitButton.disabled = false;
            }
        });
    });

    return { open: open };
})();