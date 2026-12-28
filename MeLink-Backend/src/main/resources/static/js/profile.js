(() => {
    const byId = id => document.getElementById(id);
    const text = byId('profile').dataset;
    const form = byId('profile-form');
    const result = byId('profile-result');
    const endpoint = '/api/members/me';
    const subscription = byId('subscription-link');
    const dialog = byId('withdraw-dialog');
    const withdrawal = byId('withdraw-form');

    async function load(refreshSchools = false) {
        byId('profile-reload').hidden = true;
        result.textContent = '';
        try {
            const {account, schools, plan} = await MelinkApi.get(endpoint);
            byId('profile-email').textContent = account.email;
            byId('role').textContent = account.role === 'ADMIN' ? text.admin : text.user;
            if (!refreshSchools) {
                form.elements.nickname.value = account.nickname;
                form.elements.notifications.checked = account.notifications;
            }
            const info = [plan.premium ? text.paid : text.free];
            if (plan.premium) {
                subscription.href = subscription.dataset.url;
                subscription.textContent = subscription.dataset.manage;
                if (plan.endsAt) info.push(text.ends + ' ' + plan.endsAt.slice(0, 10));
                if (plan.nextBillingAt) info.push(text.next + ' ' + plan.nextBillingAt.slice(0, 10));
            }
            byId('subscription-info').textContent = info.join(' · ');
            const list = byId('following');
            list.replaceChildren();
            if (!schools.length) list.append(MelinkApi.el('li', '', text.empty));
            for (const school of schools) {
                const row = document.createElement('li');
                const link = MelinkApi.el('a', '', school.schoolName);
                link.href = '/schools/' + school.schoolId;
                row.append(link);
                if (school.representative) row.append(MelinkApi.el('strong', '', text.main));
                list.append(row);
            }
            form.hidden = byId('overview').hidden = false;
            byId('leave').disabled = false;
        } catch {
            result.textContent = text.fail;
            byId('profile-reload').hidden = false;
        }
    }

    subscription.onclick = async event => {
        event.preventDefault();
        try {
            const response = await fetch(subscription.href, {method: 'HEAD'});
            if (response.ok && !response.redirected) location.assign(subscription.href);
            else result.textContent = text.unavailable;
        } catch {
            result.textContent = text.fail;
        }
    };

    form.onsubmit = async event => {
        event.preventDefault();
        const nickname = form.elements.nickname.value.trim();
        if (!nickname) {
            result.textContent = text.invalid;
            return;
        }
        const submit = form.querySelector('button[type=submit]');
        if (submit.disabled) return;
        submit.disabled = true;
        try {
            const account = await MelinkApi.patch(endpoint, {nickname, notifications: form.elements.notifications.checked});
            form.elements.nickname.value = account.nickname;
            result.textContent = text.saved;
        } catch (error) {
            result.textContent = error.status === 409 ? text.taken : text.fail;
        } finally {
            submit.disabled = false;
        }
    };

    byId('leave').onclick = () => dialog.showModal();
    byId('close-withdraw').onclick = () => dialog.close();
    dialog.onclose = () => {
        withdrawal.reset();
        byId('withdraw-error').textContent = '';
    };
    const submit = withdrawal.querySelector('button[type=submit]');
    dialog.oncancel = event => { if (submit.disabled) event.preventDefault(); };
    withdrawal.onsubmit = async event => {
        event.preventDefault();
        if (submit.disabled) return;
        submit.disabled = byId('close-withdraw').disabled = true;
        try {
            await MelinkApi.post(endpoint + '/withdraw', {
                password: withdrawal.elements.password.value,
                confirmed: withdrawal.elements.confirmed.checked
            });
            location.replace('/');
        } catch (error) {
            byId('withdraw-error').textContent = error.status === 400 ? text.wrong : text.fail;
            withdrawal.elements.password.value = '';
        } finally {
            submit.disabled = byId('close-withdraw').disabled = false;
        }
    };
    byId('profile-reload').onclick = () => load();
    byId('child-form').addEventListener('child-saved', () => load(true));
    load();
})();
