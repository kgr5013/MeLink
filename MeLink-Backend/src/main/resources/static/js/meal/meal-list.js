// 급식 화면 (SCR-09): 학교·날짜·탭에 따라 급식을 불러와서 그림
(function () {
    const root = document.getElementById('meal-page');
    if (!root) {
        return;
    }

    const lang = root.dataset.lang === 'vi' ? 'vi' : 'ko';
    const msg = root.dataset;

    const schoolSelect = root.querySelector('[data-role="school"]');
    const dateLabel = root.querySelector('[data-role="date-label"]');
    const tabLock = root.querySelector('[data-role="tab-lock"]');
    const menuEl = root.querySelector('[data-role="menu"]');
    const allergyPrompt = root.querySelector('[data-role="allergy-prompt"]');
    const ingredientEl = root.querySelector('[data-role="ingredient"]');
    const ingredientLock = root.querySelector('[data-role="ingredient-lock"]');
    const tabs = root.querySelectorAll('[data-tab]');

    let mode = 'day';
    let date = todayIso();
    let weekDay = null;        // 이번 주 탭에서 선택한 요일 날짜
    let schoolId = null;
    let current = null;
    let selectedItemId = null;

    // ----- 날짜 -----
    function todayIso() {
        return toIso(new Date());
    }

    function toIso(d) {
        return d.getFullYear() + '-'
            + String(d.getMonth() + 1).padStart(2, '0') + '-'
            + String(d.getDate()).padStart(2, '0');
    }

    function parseIso(iso) {
        return new Date(iso + 'T00:00:00');
    }

    function addDays(iso, n) {
        const d = parseIso(iso);
        d.setDate(d.getDate() + n);
        return toIso(d);
    }

    // 12.14 (월) / 12.14 (T2)
    function shortDate(iso) {
        const d = parseIso(iso);
        const weekday = new Intl.DateTimeFormat(lang === 'vi' ? 'vi-VN' : 'ko-KR', { weekday: 'short' }).format(d);
        return (d.getMonth() + 1) + '.' + d.getDate() + ' (' + weekday + ')';
    }

    // ----- 요소 만들기 -----
    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) {
            node.className = className;
        }
        if (text !== undefined && text !== null) {
            node.textContent = text;
        }
        return node;
    }

    function emptyBox(title, desc, action) {
        const box = el('div', 'meal-empty');
        box.appendChild(el('strong', null, title));
        if (desc) {
            box.appendChild(el('p', null, desc));
        }
        if (action) {
            box.appendChild(action);
        }
        return box;
    }

    // 베트남어 성조가 분리돼서 깨져 보이는 것 방지
    function nfc(text) {
        return text ? text.normalize('NFC') : text;
    }

    // ----- 이름 표시 -----
    // 설정 언어 이름만 (베트남어 이름이 없으면 한국어)
    function mainName(item) {
        if (lang === 'vi' && item.menuNameVi) {
            return nfc(item.menuNameVi);
        }
        return item.menuNameKo;
    }

    // 알레르기 목록: 자녀 알레르기는 따로 표시
    // 난류(1), 대두(5)
    function allergyNodes(item) {
        const mine = current.childAllergyNumbers || [];
        const nodes = [];

        for (let i = 0; i < item.allergies.length; i++) {
            const a = item.allergies[i];
            const name = (lang === 'vi' && a.nameVi) ? nfc(a.nameVi) : a.nameKo;

            if (i > 0) {
                nodes.push(document.createTextNode(', '));
            }

            const span = el('span', null, name + '(' + a.number + ')');
            if (mine.indexOf(a.number) !== -1) {
                span.className = 'meal-allergy-hit';
            }
            nodes.push(span);
        }
        return nodes;
    }

    // 자녀 알레르기가 들어간 메뉴인지
    function isCaution(item) {
        const mine = current.childAllergyNumbers || [];
        for (let i = 0; i < item.allergies.length; i++) {
            if (mine.indexOf(item.allergies[i].number) !== -1) {
                return true;
            }
        }
        return false;
    }

    function isEmptyDay(day) {
        return !day || day.noMeal || day.items.length === 0;
    }

    // 그날 메뉴 중 자녀 알레르기 메뉴가 하나라도 있는지
    function hasCaution(day) {
        if (isEmptyDay(day)) {
            return false;
        }
        for (let i = 0; i < day.items.length; i++) {
            if (isCaution(day.items[i])) {
                return true;
            }
        }
        return false;
    }

    // 메뉴 한 줄 (누르면 오른쪽 재료 설명 선택)
    function menuRow(item) {
        const row = el('button', 'meal-row');
        row.type = 'button';

        if (isCaution(item)) {
            row.appendChild(el('span', 'meal-caution', msg.msgCaution));
        }
        if (item.mealItemId === selectedItemId) {
            row.classList.add('is-selected');
        }

        const text = el('span');
        text.appendChild(el('span', 'meal-row-name', mainName(item)));
        if (item.allergies.length > 0) {
            const sub = el('span', 'meal-row-sub');
            sub.append(...allergyNodes(item));
            text.appendChild(sub);
        }
        row.appendChild(text);

        row.addEventListener('click', function () {
            selectedItemId = item.mealItemId;
            renderMenu();
            renderIngredient();
        });
        return row;
    }

    // 날짜별 급식 묶기
    function daysByDate() {
        const byDate = {};
        for (let i = 0; i < current.days.length; i++) {
            const day = current.days[i];
            if (!byDate[day.mealDate]) {
                byDate[day.mealDate] = day;
            }
        }
        return byDate;
    }

    // 이번 주 탭에서 처음 선택할 요일
    // 보던 날짜에 급식이 있으면 그날 → 없으면 급식 있는 첫 요일 → 그것도 없으면 월요일
    function pickWeekDay(data) {
        const byDate = daysByDate();

        if (date >= data.from && date <= data.to && !isEmptyDay(byDate[date])) {
            return date;
        }

        let cursor = data.from;
        while (cursor <= data.to) {
            if (!isEmptyDay(byDate[cursor])) {
                return cursor;
            }
            cursor = addDays(cursor, 1);
        }
        return data.from;
    }

    // 이번 주 탭의 요일 버튼 줄
    function weekDayButtons(byDate) {
        const bar = el('div', 'meal-week-days');

        let cursor = current.from;
        while (cursor <= current.to) {
            const iso = cursor;
            const button = el('button', 'meal-week-day', shortDate(iso));
            button.type = 'button';

            if (iso === weekDay) {
                button.classList.add('is-active');
            }
            if (isEmptyDay(byDate[iso])) {
                button.classList.add('is-empty');
            }
            if (hasCaution(byDate[iso])) {
                button.classList.add('has-caution');
            }

            button.addEventListener('click', function () {
                weekDay = iso;
                date = iso;   // 고른 요일을 기준 날짜로 (다음 주로 넘어가도 같은 요일 기준)
                selectedItemId = null;
                renderMenu();
                renderIngredient();
            });
            bar.appendChild(button);
            cursor = addDays(cursor, 1);
        }
        return bar;
    }

    // 왼쪽 메뉴 목록: 하루 탭은 그날, 이번 주 탭은 선택한 요일만
    function renderMenu() {
        const byDate = daysByDate();
        const nodes = [];

        let showDate = current.from;
        let hint = msg.msgEmptyDayHint;
        if (mode === 'week') {
            nodes.push(weekDayButtons(byDate));
            showDate = weekDay;
            hint = msg.msgEmptyWeekHint;
        }

        const day = byDate[showDate];
        if (isEmptyDay(day)) {
            nodes.push(emptyBox(msg.msgEmptyDay, hint));
        } else {
            for (let k = 0; k < day.items.length; k++) {
                nodes.push(menuRow(day.items[k]));
            }
        }
        menuEl.replaceChildren(...nodes);
    }

    function findItem(itemId) {
        for (let i = 0; i < current.days.length; i++) {
            const items = current.days[i].items;
            for (let k = 0; k < items.length; k++) {
                if (items[k].mealItemId === itemId) {
                    return items[k];
                }
            }
        }
        return null;
    }

    // 오른쪽 재료 설명: 유료면 내용, 무료면 잠금
    function renderIngredient() {
        const premium = current && current.premium;
        ingredientLock.hidden = premium;
        ingredientEl.hidden = !premium;
        if (!premium) {
            return;
        }

        const item = selectedItemId ? findItem(selectedItemId) : null;
        if (!item) {
            ingredientEl.replaceChildren(el('p', null, msg.msgIngredientPick));
            return;
        }

        // 설정 언어의 설명만 보여줌
        const description = (lang === 'vi')
            ? nfc(item.ingredientDescriptionVi)
            : item.ingredientDescriptionKo;

        const nodes = [el('span', 'meal-row-name', mainName(item))];
        nodes.push(el('p', null, description || msg.msgIngredientNone));
        ingredientEl.replaceChildren(...nodes);
    }

    // 학교 선택 드롭다운 (1곳이면 비활성)
    function renderSchools() {
        const schools = current.schools || [];
        const options = [];
        for (let i = 0; i < schools.length; i++) {
            const option = el('option', null, schools[i].schoolName);
            option.value = schools[i].schoolId;
            option.selected = schools[i].schoolId === current.schoolId;
            options.push(option);
        }
        schoolSelect.replaceChildren(...options);
        schoolSelect.disabled = schools.length <= 1;
        schoolSelect.parentElement.hidden = schools.length === 0;
    }

    function renderDateLabel() {
        if (mode === 'week' && current) {
            dateLabel.textContent = shortDate(current.from) + ' ~ ' + shortDate(current.to);
        } else {
            dateLabel.textContent = shortDate(date);
        }
    }

    function render(data) {
        current = data;
        tabLock.hidden = data.premium;

        // 학교는 있는데 자녀 알레르기가 없으면 등록 안내
        allergyPrompt.hidden = !data.schoolId || data.allergyRegistered;

        if (mode === 'week') {
            weekDay = pickWeekDay(data);
        }

        renderSchools();
        renderDateLabel();

        if (!data.schoolId) {
            const link = el('a', null, '›');
            link.href = '/schools';
            menuEl.replaceChildren(emptyBox(msg.msgEmptySchool, null, link));
            renderIngredient();
            return;
        }

        renderMenu();
        renderIngredient();
    }

    async function load() {
        menuEl.replaceChildren(el('p', 'meal-empty', msg.msgLoading));
        renderDateLabel();

        const params = new URLSearchParams({ date: date });
        if (schoolId) {
            params.set('schoolId', schoolId);
        }
        const url = (mode === 'day' ? '/api/meals/day?' : '/api/meals/week?') + params.toString();

        try {
            const res = await fetch(url, { headers: { Accept: 'application/json' } });

            if (res.status === 403) {
                tabLock.hidden = false;
                menuEl.replaceChildren(emptyBox(msg.msgPremiumWeekTitle, msg.msgPremiumWeekDesc));
                ingredientLock.hidden = false;
                ingredientEl.hidden = true;
                return;
            }
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            render(await res.json());
        } catch (e) {
            console.error('[meal] 급식 불러오기 실패', e);
            const retry = el('button', null, msg.msgRetry);
            retry.type = 'button';
            retry.addEventListener('click', load);
            menuEl.replaceChildren(emptyBox(msg.msgError, null, retry));
        }
    }

    // ----- 이벤트 -----
    for (let i = 0; i < tabs.length; i++) {
        tabs[i].addEventListener('click', function () {
            mode = this.dataset.tab;
            for (let j = 0; j < tabs.length; j++) {
                tabs[j].classList.toggle('is-active', tabs[j] === this);
            }
            // 오늘 탭을 누르면 항상 오늘 날짜로
            if (mode === 'day') {
                date = todayIso();
            }
            selectedItemId = null;
            load();
        });
    }

    // 하루 탭은 하루씩, 주간 탭은 한 주씩 이동
    root.querySelector('[data-role="prev"]').addEventListener('click', function () {
        date = addDays(date, mode === 'week' ? -7 : -1);
        selectedItemId = null;
        load();
    });

    root.querySelector('[data-role="next"]').addEventListener('click', function () {
        date = addDays(date, mode === 'week' ? 7 : 1);
        selectedItemId = null;
        load();
    });

    schoolSelect.addEventListener('change', function () {
        schoolId = this.value;
        selectedItemId = null;
        load();
    });

    load();
})();