// 가정통신문 사진 업로드 화면: 사진을 고르고 올린 뒤, 진행 상태를 2초마다 확인한다.
document.addEventListener('DOMContentLoaded', () => {
    const MAX_FILE_COUNT = 3;                   // NoticeUploadService의 값과 같게 둔다.
    const MAX_FILE_BYTES = 10 * 1024 * 1024;    // application.properties의 max-file-size
    const MAX_TOTAL_BYTES = 14 * 1024 * 1024;
    const POLL_MILLIS = 2000;
    const MAX_POLL_COUNT = 300;                 // 10분
    const STEP_OF = { OCR: 1, MASKING: 2, SUMMARY: 3, COMPLETED: 3 };

    const form = document.getElementById('uploadForm');
    if (!form) return; // 무료 회원이거나 팔로우한 학교가 없을 때
    const texts = form.dataset;

    const find = (id) => document.getElementById(id);
    const toggle = (id, visible) => find(id).classList.toggle('hidden', !visible);
    const photoBox = find('photoBox');
    const photoInput = find('photoInput');
    const steps = Array.from(find('uploadSteps').children);

    let photos = [];       // { file, url }
    let working = false;   // 올리는 중이거나 처리 중
    let step = 0;
    let pollCount = 0;

    // ===== 사진 고르기 =====
    photoInput.addEventListener('change', () => {
        addPhotos(photoInput.files);
        photoInput.value = ''; // 같은 사진을 다시 골라도 change가 일어나게 한다.
    });
    photoBox.addEventListener('dragover', (e) => {
        e.preventDefault();
        photoBox.classList.add('is-over');
    });
    photoBox.addEventListener('dragleave', () => photoBox.classList.remove('is-over'));
    photoBox.addEventListener('drop', (e) => {
        e.preventDefault();
        photoBox.classList.remove('is-over');
        addPhotos(e.dataTransfer.files);
    });

    const totalBytes = () => photos.reduce((sum, photo) => sum + photo.file.size, 0);

    function addPhotos(files) {
        if (working) return;
        showError('');
        for (const file of files) {
            if (!['image/jpeg', 'image/png'].includes(file.type)) {
                showError(texts.errorFormat);
            } else if (file.size > MAX_FILE_BYTES || totalBytes() + file.size > MAX_TOTAL_BYTES) {
                showError(texts.errorSize);
            } else if (photos.length >= MAX_FILE_COUNT) {
                showError(texts.errorCount);
            } else {
                photos.push({ file: file, url: URL.createObjectURL(file) });
            }
        }
        showPhotos();
    }

    function removePhoto(photo) {
        URL.revokeObjectURL(photo.url);
        photos = photos.filter(other => other !== photo);
        showPhotos();
    }

    function showPhotos() {
        photoBox.querySelectorAll('.upload-photo').forEach(item => item.remove());
        photos.forEach(photo => {
            const item = MelinkApi.el('div', 'upload-photo');
            const image = MelinkApi.el('img');
            image.src = photo.url;
            image.alt = photo.file.name;
            const button = MelinkApi.el('button', 'btn btn-small', texts.remove);
            button.type = 'button';
            button.disabled = working;
            button.addEventListener('click', () => removePhoto(photo));
            item.append(image, button);
            photoBox.insertBefore(item, find('photoPick'));
        });
        find('photoPickText').textContent = photos.length ? texts.pickMore : texts.pick;
        toggle('photoPick', !working && photos.length < MAX_FILE_COUNT);
        updateSubmit();
    }

    // ===== 업로드 =====
    // 종류·사진·안내 확인이 모두 있어야 올릴 수 있다.
    const selectedType = () => form.querySelector('input[name="noticeType"]:checked');

    function updateSubmit() {
        find('submitButton').disabled = working || !selectedType() || !photos.length || !find('confirmCheck').checked;
    }

    form.addEventListener('change', updateSubmit);
    form.addEventListener('submit', (e) => {
        e.preventDefault();
        upload();
    });

    async function upload() {
        if (find('submitButton').disabled) return;
        const body = new FormData();
        body.append('noticeType', selectedType().value);
        body.append('schoolId', find('schoolSelect').value);
        body.append('confirmed', 'true');
        photos.forEach(photo => body.append('files', photo.file));

        showError('');
        resetResult();
        setWorking(true);
        pollCount = 0;
        showStage('OCR', texts.stateOcr);
        try {
            const result = await MelinkApi.post('/api/letters/uploads', body);
            poll(result.uploadId);
        } catch (e) {
            showFailure(e.message, texts.retry);
        }
    }

    function setWorking(value) {
        working = value;
        form.querySelectorAll('input, select').forEach(input => { input.disabled = value; });
        showPhotos();
    }

    // ===== 진행 상태 =====
    async function poll(uploadId) {
        // 너무 오래 걸리면 확인을 멈춘다. 정리는 서버에서 계속된다.
        if (++pollCount > MAX_POLL_COUNT) {
            find('stateText').textContent = texts.stateDelayed;
            setWorking(false);
            return;
        }

        let status;
        try {
            status = await MelinkApi.get('/api/letters/uploads/' + uploadId);
        } catch (e) {
            // 업로드 기록이 사라졌으면(404) 멈추고, 잠깐 끊긴 것이면 계속 확인한다.
            if (e.status === 404) {
                showFailure(texts.stateFailed, texts.retry);
            } else {
                setTimeout(() => poll(uploadId), POLL_MILLIS);
            }
            return;
        }

        if (status.stage === 'UNREADABLE') {
            showFailure(texts.stateUnreadable, texts.retake);
        } else if (status.stage === 'FAILED') {
            showFailure(texts.stateFailed, texts.retry);
        } else if (status.stage === 'COMPLETED') {
            await showCompleted(status.noticeId);
        } else {
            showProgress(status);
            setTimeout(() => poll(uploadId), POLL_MILLIS);
        }
    }

    function showProgress(status) {
        if (status.stage === 'OCR') showStage('OCR', texts.stateOcr);
        if (status.stage === 'MASKING') showStage('MASKING', texts.stateMasking);
        if (status.stage === 'SUMMARY') {
            // 정리에 실패해도 서버가 자동으로 다시 시도하므로 계속 확인한다.
            showStage('SUMMARY', status.summaryFailed ? texts.stateDelayed : texts.stateSummary);
            showDetailLink(status.noticeId);
        }
    }

    function showStage(stage, text) {
        step = STEP_OF[stage];
        steps.forEach((item, index) => {
            item.classList.toggle('is-on', index < step);
            item.classList.remove('is-failed');
        });
        find('stateText').textContent = text;
    }

    // 고른 사진과 선택은 그대로 두어 바로 다시 올릴 수 있게 한다.
    function showFailure(message, buttonText) {
        steps[step - 1].classList.add('is-failed');
        find('stateText').textContent = message;
        find('retryButton').textContent = buttonText;
        toggle('retryButton', true);
        find('retryButton').dataset.retake = String(buttonText === texts.retake);
        setWorking(false);
    }

    find('retryButton').addEventListener('click', () => {
        if (find('retryButton').dataset.retake !== 'true') {
            upload();
            return;
        }
        photos.slice().forEach(removePhoto);
        resetResult();
        photoInput.click();
    });

    // ===== 결과 =====
    async function showCompleted(noticeId) {
        showStage('COMPLETED', texts.stateCompleted);
        showDetailLink(noticeId);
        try {
            const letter = await MelinkApi.get('/api/letters/' + noticeId);
            const isVi = texts.lang === 'vi';
            const tasks = isVi && letter.tasksVi && letter.tasksVi.length ? letter.tasksVi : letter.tasks;
            find('resultSummary').textContent = isVi ? (letter.summaryVi || letter.summaryKo) : (letter.summaryKo || letter.summaryVi);
            (tasks || []).forEach(task => find('resultTasks').appendChild(MelinkApi.el('li', '', task)));
            toggle('resultBox', true);
        } catch (e) {
            // 미리보기를 못 불러와도 상세 보기 버튼으로 볼 수 있다.
        }
        // 다음 사진을 올릴 수 있게 고른 사진과 확인 체크를 비운다.
        find('confirmCheck').checked = false;
        photos.slice().forEach(removePhoto);
        setWorking(false);
    }

    function showDetailLink(noticeId) {
        find('detailLink').href = '/letters/' + noticeId;
        toggle('detailLink', true);
    }

    function resetResult() {
        find('resultTasks').replaceChildren();
        ['resultBox', 'retryButton', 'detailLink'].forEach(id => toggle(id, false));
    }

    function showError(message) {
        find('uploadError').textContent = message;
        toggle('uploadError', Boolean(message));
    }

    // 뒤로 가기로 돌아왔을 때 브라우저가 되살린 선택도 버튼에 반영한다.
    updateSubmit();
});
