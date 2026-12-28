(() => {
    const endpoint = '/api/members/me/children';
    const root = document.querySelector('#family');
    const text = root.dataset;
    const form = root.querySelector('#child-form');
    const {childName, schoolId, grade} = form.elements;
    const keyword = root.querySelector('#keyword');
    const list = root.querySelector('#children');
    const status = root.querySelector('#child-status');
    const submit = form.querySelector('[type=submit]');
    const cancel = root.querySelector('#cancel');
    const retry = root.querySelector('#retry');
    const skip = root.querySelector('#skip');
    let family;
    let schools = [];
    let editing;

    function filterSchools() {
        const term = keyword.value.trim();
        schoolId.replaceChildren(new Option(text.select, ''));
        for (const item of schools) {
            if (item.schoolName.includes(term)) {
                schoolId.add(new Option(item.schoolName, item.schoolId));
            }
        }
        if (schoolId.length === 1) schoolId.options[0].text = text.none;
    }

    function openForm(child) {
        editing = child?.childId;
        form.reset();
        status.textContent = '';
        form.hidden = !child && !family.premium && family.children.length > 0;
        cancel.hidden = !child;
        submit.textContent = child ? text.save : text.add;
        filterSchools();
        if (child) {
            childName.value = child.childName;
            schoolId.value = child.schoolId;
            grade.value = child.grade;
            childName.focus();
        }
    }

    // 검색 순서나 현재 편집 중인 선택값 대신 저장된 자녀의 학교를 사용한다.
    async function showFollow(container, child) {
        const url = '/api/school-follows';
        const labels = list.dataset;
        const label = value => value.replace('{school}', () => child.schoolName);
        const button = MelinkApi.el('button', 'follow-child', label(labels.follow));
        button.type = 'button';
        button.disabled = true;
        container.replaceChildren(button);

        function display(follows) {
            const match = follows.find(item => item.schoolId === child.schoolId);
            if (match && match.schoolName === child.schoolName) {
                container.replaceChildren(MelinkApi.el('strong', '', label(labels.following)));
            } else if (!match && follows.length === 1) {
                const other = follows[0];
                const link = MelinkApi.el('a', '', labels.other.replace('{school}', () => other.schoolName));
                link.href = '/schools/' + other.schoolId;
                container.replaceChildren(link);
            } else if (follows.length) {
                container.textContent = labels.unverified;
            } else {
                button.disabled = false;
            }
        }

        button.onclick = async () => {
            button.disabled = true;
            status.textContent = '';
            try {
                const school = await MelinkApi.get('/api/schools/' + child.schoolId);
                if (!button.isConnected) return;
                if (school.schoolId !== child.schoolId || school.schoolName !== child.schoolName) {
                    container.textContent = labels.unverified;
                    return;
                }
                if (!school.followed) await MelinkApi.post(url, {schoolId: child.schoolId});
                const follows = await MelinkApi.get(url);
                if (!button.isConnected) return;
                display(follows);
                if (!follows.length) status.textContent = labels.unverified;
                form.dispatchEvent(new Event('child-saved'));
            } catch {
                status.textContent = labels.unverified;
                retry.hidden = false;
            }
        };
        try {
            display(await MelinkApi.get(url));
        } catch {
            container.textContent = labels.unverified;
            retry.hidden = false;
        }
    }

    function render(data) {
        family = data;
        root.querySelector('#plan').textContent = data.premium ? text.paid : text.free;
        list.replaceChildren();
        if (!data.children.length) list.append(MelinkApi.el('li', '', text.empty));
        for (const child of data.children) {
            const row = document.createElement('li');
            const edit = MelinkApi.el('button', '', text.edit);
            edit.onclick = () => openForm(child);
            const level = grade.querySelector('[value="' + child.grade + '"]').textContent;
            const actions = MelinkApi.el('div', 'child-actions');
            const allergy = MelinkApi.el('button', '', root.querySelector('#allergies').dataset.label);
            allergy.dataset.child = child.childId;
            allergy.dataset.name = child.childName;
            actions.append(edit, allergy);
            row.append(MelinkApi.el('span', '', [child.childName, child.schoolName, level].join(' · ')), actions);
            list.append(row);
            if (!data.premium) {
                const follow = MelinkApi.el('div', 'child-follow');
                row.append(follow);
                showFollow(follow, child);
            }
        }
        if (skip) {
            skip.hidden = data.children.length > 0;
            root.querySelector('#child-next').hidden = !skip.hidden;
        }
        openForm();
    }

    async function load() {
        retry.hidden = true;
        try {
            // 지원 지역 목록을 페이지 단위로 받아 학교 이름을 입력할 때 즉시 필터링한다.
            const data = await MelinkApi.get(endpoint);
            const items = [];
            for (let page = 0; ; page++) {
                const batch = await MelinkApi.get('/api/schools?size=50&page=' + page);
                items.push(...batch.filter(item => item.address?.includes('화성시')));
                if (batch.length < 50) break;
            }
            schools = items;
            render(data);
            if (!schools.length) {
                status.textContent = text.none;
                retry.hidden = false;
            }
        } catch {
            status.textContent = text.fail;
            retry.hidden = false;
        }
    }

    keyword.oninput = filterSchools;
    cancel.onclick = () => openForm();
    retry.onclick = load;
    form.onsubmit = async event => {
        event.preventDefault();
        if (submit.disabled) return;
        const body = {childName: childName.value.trim(), schoolId: Number(schoolId.value), grade: Number(grade.value)};
        if (!body.childName) {
            status.textContent = text.invalid;
            return;
        }
        const controls = root.querySelectorAll('#child-form button, #child-form input, #child-form select, #children button');
        controls.forEach(control => control.disabled = true);
        try {
            const data = editing ? await MelinkApi.patch(endpoint + '/' + editing, body)
                : await MelinkApi.post(endpoint, body);
            render(data);
            status.textContent = text.saved;
            if (data.premium) form.dispatchEvent(new Event('child-saved'));
        } catch (error) {
            status.textContent = error.status === 403 ? text.free : error.status === 400 ? text.invalid : text.fail;
        } finally {
            controls.forEach(control => control.disabled = false);
        }
    };
    load();
})();
