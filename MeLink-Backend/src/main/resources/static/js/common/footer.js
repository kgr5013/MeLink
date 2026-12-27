// 푸터 이용약관·개인정보처리방침·문의 팝업
(function () {
    const footer = document.querySelector('.footer');
    if (!footer) {
        return;
    }

    const openButtons = footer.querySelectorAll('[data-footer-open]');
    for (let i = 0; i < openButtons.length; i++) {
        openButtons[i].addEventListener('click', function () {
            const dialog = document.getElementById('footer-dialog-' + this.dataset.footerOpen);
            if (dialog && typeof dialog.showModal === 'function') {
                dialog.showModal();
            }
        });
    }

    const dialogs = footer.querySelectorAll('.footer-dialog');
    for (let i = 0; i < dialogs.length; i++) {
        const dialog = dialogs[i];

        const closeButton = dialog.querySelector('[data-footer-close]');
        if (closeButton) {
            closeButton.addEventListener('click', function () {
                dialog.close();
            });
        }

        // 팝업 바깥(어두운 배경)을 누르면 닫기
        dialog.addEventListener('click', function (event) {
            if (event.target === dialog) {
                dialog.close();
            }
        });
    }
})();