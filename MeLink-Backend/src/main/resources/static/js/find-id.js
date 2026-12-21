(() => {
    const form = document.querySelector('#auth');
    const nickname = document.querySelector('#nickname');
    const code = document.querySelector('#code');
    const send = document.querySelector('#send');
    const submit = form.querySelector('[type=submit]');
    const result = document.querySelector('#result');
    const message = document.querySelector('#mail-status');
    const recovered = document.querySelector('#recovered');
    const counter = document.querySelector('#timer');
    let interval;
    let version = 0;

    nickname.oninput = () => {
        version++;
        clearInterval(interval);
        code.value = message.textContent = counter.textContent = result.textContent = recovered.textContent = '';
        send.disabled = false;
        submit.disabled = true;
    };

    send.onclick = async () => {
        if (!nickname.reportValidity()) return;
        const current = ++version;
        send.disabled = submit.disabled = true;
        clearInterval(interval);
        recovered.textContent = result.textContent = counter.textContent = code.value = '';
        message.textContent = '인증 코드를 요청하고 있어요.';
        try {
            await MelinkApi.post('/api/auth/id-codes', {nickname: nickname.value});
            if (current !== version) return;
            message.textContent = '일치하는 계정이 있다면 가입한 이메일로 인증 코드를 보냈습니다.';
            submit.disabled = false;
            code.focus();
            send.textContent = '재발송';
            const end = Date.now() + 300000;
            const tick = () => {
                const left = Math.max(0, Math.ceil((end - Date.now()) / 1000));
                counter.textContent = Math.floor(left / 60) + ':' + String(left % 60).padStart(2, '0');
                send.disabled = left > 240;
                if (!left) {
                    clearInterval(interval);
                    submit.disabled = true;
                    message.textContent = '인증 코드를 다시 요청하세요.';
                }
            };
            interval = setInterval(tick, 1000);
            tick();
        } catch (error) {
            if (current !== version) return;
            send.disabled = false;
            message.textContent = error.message;
        }
    };

    form.onsubmit = async event => {
        event.preventDefault();
        if (submit.disabled) return;
        const current = version;
        submit.disabled = true;
        result.textContent = '';
        try {
            const email = await MelinkApi.post('/api/auth/ids', {nickname: nickname.value, code: code.value});
            if (current !== version) return;
            clearInterval(interval);
            counter.textContent = code.value = message.textContent = '';
            recovered.textContent = '가입한 아이디는 ' + email + '입니다.';
            send.disabled = false;
        } catch (error) {
            if (current !== version) return;
            result.textContent = error.message;
            submit.disabled = false;
        }
    };
})();
