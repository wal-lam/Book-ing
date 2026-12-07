const periodForm = document.getElementById('period-form');
const fromInput = document.getElementById('stats-from');
const toInput = document.getElementById('stats-to');
const hourBars = document.getElementById('hour-bars');
const roomBars = document.getElementById('room-bars');
const barTemplate = document.getElementById('bar-template');

const BASIS_DESC = {
    time: '이용률 = 실제로 좌석을 쓴 시간 ÷ (좌석 수 × 운영 시간). 이용 중인 좌석은 지금까지 쓴 시간만 셉니다.',
    count: '그 시간대(열람실)에서 시작한 이용 건수입니다. 막대 길이는 가장 많은 값을 기준으로 한 비율입니다.'
};

// 마지막으로 받은 통계. 기준(시간/건수)을 바꿀 때는 다시 요청하지 않고 이 값으로 다시 그린다
let stats = null;

// Date -> "2026-12-07" (toISOString은 UTC 기준이라 한국 자정 전후로 날짜가 어긋나서 직접 만든다)
function toDateString(date) {
    return date.getFullYear() + '-'
        + String(date.getMonth() + 1).padStart(2, '0') + '-'
        + String(date.getDate()).padStart(2, '0');
}

// 오늘부터 거슬러 days일 (오늘 포함)
function setPeriod(days) {
    const to = new Date();
    const from = new Date();
    from.setDate(from.getDate() - (days - 1));
    fromInput.value = toDateString(from);
    toInput.value = toDateString(to);
    loadStats();
}

async function loadStats() {
    const res = await fetch('/api/admin/stats?from=' + fromInput.value + '&to=' + toInput.value);
    if (!res.ok) {
        const error = await res.json().catch(() => ({}));
        alert(error.message || '통계를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.');
        return;
    }

    stats = await res.json();
    document.getElementById('stats-period').textContent =
        stats.from + ' ~ ' + stats.to + ' (' + stats.days + '일)';
    render();
}

function render() {
    const basis = document.querySelector('input[name="basis"]:checked').value;
    document.getElementById('basis-desc').textContent = BASIS_DESC[basis];
    if (!stats) {
        return;
    }
    renderBars(hourBars, stats.hours, basis);
    renderBars(roomBars, stats.rooms, basis);
}

function renderBars(list, items, basis) {
    list.replaceChildren();
    // 건수는 최대값이 정해져 있지 않으므로 가장 큰 값을 100%로 본다
    const maxCount = Math.max(1, ...items.map((item) => item.count));

    items.forEach((item) => {
        const bar = barTemplate.content.cloneNode(true);
        bar.querySelector('.stats-bar-label').textContent = item.label;

        let width;
        let value;
        if (basis === 'time') {
            width = item.rate;
            value = item.rate + '%';
            bar.querySelector('.stats-bar').title =
                '사용 ' + formatHours(item.usedMinutes) + ' / 최대 ' + formatHours(item.capacityMinutes);
        } else {
            width = item.count / maxCount * 100;
            value = item.count + '건';
        }
        bar.querySelector('.stats-bar-fill').style.width = width + '%';
        bar.querySelector('.stats-bar-value').textContent = value;
        list.appendChild(bar);
    });
}

// 분 -> "12.5시간"
function formatHours(minutes) {
    return Math.round(minutes / 6) / 10 + '시간';
}

periodForm.addEventListener('click', (e) => {
    const button = e.target.closest('button[data-days]');
    if (button) {
        setPeriod(Number(button.dataset.days));
    }
});

periodForm.addEventListener('submit', (e) => {
    e.preventDefault();
    loadStats();
});

document.querySelectorAll('input[name="basis"]').forEach((radio) => {
    radio.addEventListener('change', render);
});

// 미래 날짜는 고를 수 없게
toInput.max = toDateString(new Date());
fromInput.max = toInput.max;
setPeriod(7);
