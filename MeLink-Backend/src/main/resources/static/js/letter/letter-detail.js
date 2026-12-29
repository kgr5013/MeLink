// 가정통신문 상세 화면: 상태(정리 중·실패·완료)와 요금제에 따라 보여 줄 칸을 고른다.
document.addEventListener('DOMContentLoaded', () => {
    const root = document.getElementById('letterDetail');
    const isVi = root.dataset.lang === 'vi';

    const find = (id) => document.getElementById(id);
    const show = (id) => find(id).classList.remove('hidden');

    function showText(id, text) {
        if (!text) return;
        find(id).textContent = text;
        show(id);
    }

    // 화면 언어의 글을 고르고, 없으면 다른 언어로 보여 준다.
    const pick = (ko, vi) => isVi ? (vi || ko) : (ko || vi);
    const pickList = (ko, vi) => (isVi && vi && vi.length ? vi : ko) || [];

    async function loadLetter() {
        try {
            const letter = await MelinkApi.get('/api/letters/' + root.dataset.noticeId);
            showHeader(letter);
            showBody(letter);
            show('letterBody');
        } catch (e) {
            showText('errorMessage', e.message);
        }
    }

    // ===== 머리말 =====
    function showHeader(letter) {
        find('letterTitle').textContent = pick(letter.title, letter.titleVi);
        find('letterMeta').textContent = [letter.schoolName, formatDay(letter.publishedAt)].filter(Boolean).join(' · ');

        if (letter.category) {
            // APPLICATION → data-application에 적어 둔 문구
            showText('category', find('category').dataset[letter.category.toLowerCase()]);
        }
        if (letter.replyRequired) show('replyBadge');
        if (letter.dueDate) {
            showText('dDay', dDay(letter.dueDate));
            find('dueDate').textContent = formatDay(letter.dueDate);
            show('dueLine');
        }
        showText('summary', pick(letter.summaryKo, letter.summaryVi));
    }

    // ===== 본문 =====
    function showBody(letter) {
        if (letter.processingStatus === 'FAILED') {
            find('originalText').textContent = letter.originalText || '';
            show('failedBox');
            return;
        }
        if (letter.processingStatus !== 'COMPLETED') {
            show('pendingBox');
            return;
        }
        show('reportButton'); // 무료 회원도 한 줄 요약과 마감일은 보므로 신고할 수 있다.
        if (!letter.premium) {
            show('lockedBox');
            return;
        }
        const content = pick(letter.contentKo, letter.contentVi);
        if (content) {
            showContent('contentRows', content);
            show('contentBox');
        }
        showTasks(letter);
    }

    // "- 항목: 내용" 한 줄을 항목과 내용으로 나눠 보여 준다.
    function showContent(id, content) {
        content.split('\n').map(line => line.trim()).filter(Boolean).forEach(line => {
            const text = line.replace(/^[-•]\s*/, '');
            const colon = text.indexOf(': ');
            const row = MelinkApi.el('div', 'letter-row');
            if (colon > 0) row.appendChild(MelinkApi.el('dt', '', text.substring(0, colon)));
            row.appendChild(MelinkApi.el('dd', '', colon > 0 ? text.substring(colon + 2) : text));
            find(id).appendChild(row);
        });
    }

    function showTasks(letter) {
        const tasks = pickList(letter.tasks, letter.tasksVi);
        const supplies = pickList(letter.supplies, letter.suppliesVi);
        const method = pick(letter.applicationMethod, letter.applicationMethodVi);
        if (!tasks.length && !supplies.length && !method) return;

        tasks.forEach(task => find('taskList').appendChild(MelinkApi.el('li', '', task)));
        if (supplies.length) {
            find('supplies').textContent = supplies.join(', ');
            show('supplyLine');
        }
        if (method) {
            find('method').textContent = method;
            show('methodLine');
        }
        show('taskBox');
    }

    // ===== 원문과 비교 (유료) =====
    // 정리문 아래에 원문을 펼친다. 처음 열 때 한 번만 불러온다.
    let compareLoaded = false;

    find('compareButton').addEventListener('click', async () => {
        const button = find('compareButton');
        const open = find('compareBox').classList.contains('hidden');

        if (open && !compareLoaded) {
            button.disabled = true;
            try {
                const compare = await MelinkApi.get('/api/letters/' + root.dataset.noticeId + '/compare');
                find('compareOriginal').textContent = compare.originalText || '';
                compareLoaded = true;
            } catch (e) {
                alert(e.message);
                return;
            } finally {
                button.disabled = false;
            }
        }

        find('compareBox').classList.toggle('hidden', !open);
        button.textContent = open ? button.dataset.close : button.dataset.open;
        button.setAttribute('aria-expanded', String(open));
    });

    // ===== 정리문 신고 (유료) =====
    find('reportButton').addEventListener('click', () => {
        ReportDialog.open('NOTICE', Number(root.dataset.noticeId));
    });

    // ===== 다시 시도 =====
    find('retryButton').addEventListener('click', async () => {
        const button = find('retryButton');
        button.disabled = true;
        try {
            await MelinkApi.post('/api/letters/' + root.dataset.noticeId + '/retry');
            find('failedBox').classList.add('hidden');
            show('pendingBox');
        } catch (e) {
            alert(e.message);
            button.disabled = false;
        }
    });

    // ===== 정리 오류 신고 =====
    find('reportButton').addEventListener('click', () => ReportDialog.open('NOTICE', Number(root.dataset.noticeId)));

    // ===== 날짜 =====
    // "2026-10-01T23:59:00" → "2026-10-01"
    function formatDay(value) {
        return value ? String(value).substring(0, 10) : '';
    }

    function dDay(value) {
        const [year, month, day] = formatDay(value).split('-').map(Number);
        const today = new Date();
        const days = Math.round((new Date(year, month - 1, day)
            - new Date(today.getFullYear(), today.getMonth(), today.getDate())) / 86400000);
        if (days < 0) return root.dataset.duePassed;
        return days === 0 ? 'D-Day' : 'D-' + days;
    }

    loadLetter();
});
