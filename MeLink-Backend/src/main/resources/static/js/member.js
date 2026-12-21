(() => {
    const form = document.querySelector('#credentials');
    const mode = form.dataset.mode;
    const fields = form.elements;
    const result = document.querySelector('#result');
    const submit = form.querySelector('[type=submit]');
    const send = document.querySelector('#send');
    const check = document.querySelector('#check');
    const params = new URLSearchParams(location.search);
    let sentTo = '';
    let checkedName = '';
    let timer;

    function loginDestination() {
        const next = params.get('next');
        return next && /^\/[a-zA-Z0-9_/-]*$/.test(next) && !next.startsWith('//') ? next : '/feed';
    }

    const googleButton = document.querySelector('#google-button');
    if (googleButton?.dataset.client) {
        const message = document.querySelector('#google-status');
        const signup = document.querySelector('#google-signup');
        const join = document.querySelector('#google-join');
        let credential;

        async function googleLogin(extra = {}) {
            join.disabled = true;
            message.textContent = 'Google 계정을 확인하고 있어요.';
            try {
                const signedIn = await MelinkApi.post('/api/auth/google', {
                    credential, remember: fields.remember.checked, ...extra
                });
                if (signedIn) {
                    credential = null;
                    location.replace(loginDestination());
                    return;
                }
                signup.hidden = signup.disabled = false;
                document.querySelector('#google-name').focus();
                message.textContent = '닉네임을 정하고 필수 약관에 동의해 주세요.';
            } catch (error) {
                message.textContent = error.message;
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
        script.onerror = () => { message.textContent = 'Google 로그인 버튼을 불러오지 못했어요. 새로고침해 주세요.'; };
        script.onload = () => {
            google.accounts.id.initialize({
                client_id: googleButton.dataset.client,
                nonce: googleButton.dataset.nonce,
                auto_select: false,
                callback: response => {
                    if (!response.credential) {
                        message.textContent = 'Google 인증을 완료하지 못했어요.';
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
            google.accounts.id.renderButton(googleButton, {type: 'standard', theme: 'outline', size: 'large', locale: 'ko'});
        };
        document.head.appendChild(script);
    }

    if (mode === 'login' && params.has('reset')) result.textContent = '비밀번호가 변경되었습니다. 다시 로그인하세요.';

    function validate() {
        const password = fields.password.value;
        if (fields.confirm) {
            fields.confirm.setCustomValidity(password === fields.confirm.value ? '' : '비밀번호가 일치하지 않습니다.');
            fields.password.setCustomValidity(new TextEncoder().encode(password).length > 72 ? '72바이트 이하로 입력하세요.' : '');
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
            status.textContent = '메일을 요청하고 있어요.';
            try {
                await MelinkApi.post('/api/auth/code', {email, purpose: mode.toUpperCase()});
                if (fields.email.value !== email) return;
                sentTo = email;
                fields.code.value = '';
                fields.code.focus();
                status.textContent = mode === 'reset' ? '가입한 주소라면 인증 메일이 발송됩니다.' : '인증 메일을 보냈습니다.';
                send.textContent = '재발송';
                const end = Date.now() + 300000;
                clearInterval(timer);
                timer = setInterval(() => {
                    const left = Math.max(0, Math.ceil((end - Date.now()) / 1000));
                    counter.textContent = Math.floor(left / 60) + ':' + String(left % 60).padStart(2, '0');
                    send.disabled = left > 240;
                    if (!left) {
                        clearInterval(timer);
                        sentTo = '';
                        status.textContent = '인증 코드를 다시 요청하세요.';
                        validate();
                    }
                }, 1000);
            } catch (error) {
                status.textContent = error.message;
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
                status.textContent = available ? '사용 가능한 닉네임입니다.' : '이미 사용 중인 닉네임입니다.';
            } catch (error) {
                status.textContent = error.message;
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
        for (const key of ['agreed', 'notifications', 'remember']) {
            if (fields[key]) data[key] = fields[key].checked;
        }
        try {
            await MelinkApi.post('/api/auth/' + mode, data);
            if (mode === 'reset') location.replace('/login?reset=1');
            else if (mode === 'signup') location.replace('/schools');
            else location.replace(loginDestination());
        } catch (error) {
            result.textContent = error.message;
            submit.disabled = false;
            validate();
        }
    };
})();
