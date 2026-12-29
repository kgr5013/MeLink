(() => {
    const text = document.querySelector('.auth-page').dataset;
    const form = document.querySelector('#credentials');
    const mode = form.dataset.mode;
    const fields = form.elements;
    const result = document.querySelector('#result');
    const submit = form.querySelector('[type=submit]');
    const send = document.querySelector('#send');
    const check = document.querySelector('#check');
    const params = new URLSearchParams(location.search);
    for (const button of document.querySelectorAll('.consent-row button')) {
        button.addEventListener('click', () => {
            document.getElementById(button.getAttribute('aria-controls')).showModal();
        });
    }
    // 로그인 후 원래 보려던 화면으로 이동 (다른 사이트 주소는 무시)
    function nextPage() {
        try {
            const url = new URL(params.get('next') || '/', location.origin);
            return url.origin === location.origin ? url.href : '/';
        } catch {
            return '/';
        }
    }

    let sentTo = '';
    let checkedName = '';
    let timer;

    const googleButton = document.querySelector('#google-button');
    if (googleButton?.dataset.client) {
        const message = document.querySelector('#google-status');
        const signup = document.querySelector('#google-signup');
        const join = document.querySelector('#google-join');
        let credential;

        async function googleLogin(extra = {}) {
            join.disabled = true;
            message.textContent = text.googleChecking;
            try {
                const signedIn = await MelinkApi.post('/api/auth/google', {
                    credential, remember: fields.remember.checked, ...extra
                });
                if (signedIn) {
                    credential = null;
                    location.replace(extra.nickname ? '/onboarding' : nextPage());
                    return;
                }
                signup.hidden = signup.disabled = false;
                document.querySelector('#google-name').focus();
                message.textContent = text.googleConsent;
            } catch (error) {
                message.textContent = error.status === 401 ? text.googleFailed : authError(error, text);
            } finally {
                join.disabled = false;
            }
        }

        join.onclick = () => {
            const inputs = signup.querySelectorAll('input');
            if (![...inputs].every(input => input.reportValidity())) return;
            googleLogin({
                nickname: document.querySelector('#google-name').value,
                terms: document.querySelector('#google-terms').checked,
                privacy: document.querySelector('#google-privacy').checked
            });
        };
        signup.onkeydown = event => {
            if (event.key === 'Enter') {
                event.preventDefault();
                join.click();
            }
        };
        const script = document.createElement('script');
        script.src = 'https://accounts.google.com/gsi/client';
        script.onerror = () => { message.textContent = text.googleLoad; };
        script.onload = () => {
            google.accounts.id.initialize({
                client_id: googleButton.dataset.client,
                nonce: googleButton.dataset.nonce,
                auto_select: false,
                callback: response => {
                    if (!response.credential) {
                        message.textContent = text.googleFailed;
                        return;
                    }
                    credential = response.credential;
                    signup.hidden = signup.disabled = true;
                    signup.querySelectorAll('input').forEach(input => {
                        if (input.type === 'checkbox') input.checked = false;
                        else input.value = '';
                    });
                    googleLogin();
                }
            });
            google.accounts.id.renderButton(googleButton, {type: 'standard', theme: 'outline', size: 'large', locale: text.locale});
        };
        document.head.appendChild(script);
    }

    if (mode === 'login' && params.has('reset')) result.textContent = text.resetDone;

    function validate() {
        const password = fields.password.value;
        if (fields.confirm) {
            fields.confirm.setCustomValidity(password === fields.confirm.value ? '' : text.mismatch);
            fields.password.setCustomValidity(new TextEncoder().encode(password).length > 72 ? text.tooLong : '');
        }
        if (mode !== 'login') {
            submit.disabled = !form.checkValidity() || !sentTo || sentTo !== fields.email.value
                || (check && checkedName !== fields.nickname.value);
        }
    }

    form.addEventListener('input', validate);
    validate();

    if (send) {
        const status = document.querySelector('#mail-status');
        const counter = document.querySelector('#timer');
        fields.email.addEventListener('input', () => {
            clearInterval(timer);
            status.textContent = counter.textContent = sentTo = fields.code.value = '';
            send.disabled = false;
        });
        send.onclick = async () => {
            if (!fields.email.reportValidity()) return;
            const email = fields.email.value;
            send.disabled = true;
            status.textContent = text.sending;
            try {
                await MelinkApi.post('/api/auth/code', {email, purpose: mode.toUpperCase()});
                if (fields.email.value !== email) return;
                sentTo = email;
                fields.code.value = '';
                fields.code.focus();
                status.textContent = mode === 'reset' ? text.resetSent : text.sent;
                send.textContent = text.resend;
                const end = Date.now() + 300000;
                clearInterval(timer);
                timer = setInterval(() => {
                    const left = Math.max(0, Math.ceil((end - Date.now()) / 1000));
                    counter.textContent = Math.floor(left / 60) + ':' + String(left % 60).padStart(2, '0');
                    send.disabled = left > 240;
                    if (!left) {
                        clearInterval(timer);
                        sentTo = '';
                        status.textContent = text.expired;
                        validate();
                    }
                }, 1000);
            } catch (error) {
                status.textContent = authError(error, text);
                send.disabled = false;
            }
            validate();
        };
    }

    if (check) {
        const status = document.querySelector('#nickname-status');
        fields.nickname.oninput = () => { checkedName = status.textContent = ''; };
        check.onclick = async () => {
            if (!fields.nickname.reportValidity()) return;
            const nickname = fields.nickname.value;
            try {
                const available = await MelinkApi.post('/api/auth/nickname', {nickname});
                if (nickname !== fields.nickname.value) return;
                checkedName = available ? nickname : '';
                status.textContent = available ? text.available : text.taken;
            } catch (error) {
                status.textContent = authError(error, text);
            }
            validate();
        };
    }

    form.onsubmit = async event => {
        event.preventDefault();
        if (submit.disabled) return;
        submit.disabled = true;
        result.textContent = '';
        const data = Object.fromEntries(new FormData(form));
        if (mode === 'signup') {
            data.agreed = fields['signup-terms'].checked && fields['signup-privacy'].checked;
        }
        for (const key of ['notifications', 'remember']) {
            if (fields[key]) data[key] = fields[key].checked;
        }
        try {
            await MelinkApi.post('/api/auth/' + mode, data);
            if (mode === 'reset') location.replace('/login?reset=1');
            else if (mode === 'signup') location.replace('/onboarding');
            else location.replace(nextPage());
        } catch (error) {
            result.textContent = authError(error, text, mode === 'login' ? text.badLogin : text.badCode);
            submit.disabled = false;
            validate();
        }
    };
})();
