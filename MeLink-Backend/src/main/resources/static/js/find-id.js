(() => {
    const text = document.querySelector('.auth-page').dataset;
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
        message.textContent = text.requesting;
        try {
            await MelinkApi.post('/api/auth/id-codes', {nickname: nickname.value});
            if (current !== version) return;
            message.textContent = text.findSent;
            submit.disabled = false;
            code.focus();
            send.textContent = text.resend;
            const end = Date.now() + 300000;
            const tick = () => {
                const left = Math.max(0, Math.ceil((end - Date.now()) / 1000));
                counter.textContent = Math.floor(left / 60) + ':' + String(left % 60).padStart(2, '0');
                send.disabled = left > 240;
                if (!left) {
                    clearInterval(interval);
                    submit.disabled = true;
                    message.textContent = text.expired;
                }
            };
            interval = setInterval(tick, 1000);
            tick();
        } catch (error) {
            if (current !== version) return;
            send.disabled = false;
            message.textContent = authError(error, text);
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
            recovered.textContent = text.recovered.replace('{email}', () => email);
            send.disabled = false;
        } catch (error) {
            if (current !== version) return;
            result.textContent = authError(error, text, text.badCode);
            submit.disabled = false;
        }
    };
})();
