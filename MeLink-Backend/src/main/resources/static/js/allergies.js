(() => {
    const dialog = document.querySelector('#allergies');
    const text = dialog.dataset;
    const family = document.querySelector('#family').dataset;
    const form = dialog.querySelector('form');
    const agree = dialog.querySelector('#allergy-agree');
    const choices = dialog.querySelector('fieldset');
    const items = dialog.querySelector('#allergy-items');
    const status = dialog.querySelector('#allergy-status');
    const save = dialog.querySelector('[type=submit]');
    const close = dialog.querySelector('#allergy-close');
    const revoke = dialog.querySelector('#allergy-revoke');
    let endpoint;
    let version = 0;
    let busy = false;

    function update() {
        choices.disabled = busy || agree.disabled || !agree.checked;
        save.disabled = choices.disabled || !items.querySelector(':checked');
    }

    function clear() {
        version++;
        form.reset();
        agree.disabled = choices.disabled = save.disabled = revoke.hidden = true;
        items.replaceChildren();
        status.textContent = '';
    }

    document.querySelector('#children').addEventListener('click', async event => {
        const button = event.target.closest('button[data-child]');
        if (!button) return;
        clear();
        const current = version;
        endpoint = '/api/members/me/children/' + button.dataset.child + '/allergies';
        dialog.querySelector('#allergy-child').textContent = button.dataset.name;
        dialog.showModal();
        try {
            const state = await MelinkApi.get(endpoint);
            if (!dialog.open || version !== current) return;
            revoke.hidden = !state.agreed;
            if (!state.configured) {
                status.textContent = text.disabled;
                return;
            }
            const options = await MelinkApi.get('/api/members/me/allergy-items');
            if (!dialog.open || version !== current) return;
            for (const option of options) {
                const label = document.createElement('label');
                const input = document.createElement('input');
                input.type = 'checkbox';
                input.value = option.number;
                input.checked = state.numbers.includes(option.number);
                label.append(input, text.language === 'vi' ? option.nameVi : option.nameKo);
                items.append(label);
            }
            agree.disabled = false;
            agree.checked = state.agreed;
            update();
        } catch {
            if (current === version) status.textContent = text.error;
        }
    });

    async function persist(remove) {
        if (busy || (!remove && save.disabled)) return;
        const numbers = Array.from(items.querySelectorAll(':checked'), item => Number(item.value));
        const agreed = agree.checked;
        const locked = agree.disabled;
        busy = close.disabled = revoke.disabled = agree.disabled = true;
        update();
        try {
            if (remove) await MelinkApi.remove(endpoint);
            else await MelinkApi.patch(endpoint, {agreed, numbers});
            document.querySelector('#child-status').textContent = remove ? text.removed : family.saved;
            dialog.close();
        } catch {
            status.textContent = family.fail;
        } finally {
            busy = close.disabled = revoke.disabled = false;
            agree.disabled = locked;
            update();
        }
    }

    form.onchange = update;
    form.onsubmit = event => {
        event.preventDefault();
        persist(false);
    };
    revoke.onclick = () => { if (confirm(text.confirm)) persist(true); };
    close.onclick = () => dialog.close();
    dialog.oncancel = event => { if (busy) event.preventDefault(); };
    dialog.onclose = clear;
})();
