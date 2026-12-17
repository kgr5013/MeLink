document.addEventListener('click', function (e) {
    const link = e.target.closest('.lang-switch a');
    if (!link) return;

    e.preventDefault();
    const sw = link.closest('.lang-switch');
    const toVi = link.classList.contains('lang-vi');

    if (sw.classList.contains('is-vi') === toVi) return;

    sw.classList.toggle('is-vi', toVi);   // 손잡이 이동
    setTimeout(function () {
        location.href = link.href;        // 0.25초 뒤 이동
    }, 250);
});