const usageCard = document.getElementById('usage-card');
const usageTiles = document.getElementById('usage-tiles');
const usageEmpty = document.getElementById('usage-empty');
const extendBtn = document.getElementById('extend-btn');
const extendDesc = document.getElementById('extend-desc');
const returnBtn = document.getElementById('return-btn');
const returnDialog = document.getElementById('return-dialog');
const gaugeValue = document.getElementById('gauge-value');

const HISTORY_STATUS = {
    IN_USE: { text: '이용 중', className: 'badge-primary' },
    RETURNED: { text: '반납', className: 'badge-info' },
    AUTO_RETURNED: { text: '자동 반납', className: 'badge-warning' },
    FORCE_RETURNED: { text: '강제 반납', className: 'badge-danger' }
};

// 현재 이용 정보. 이용 중인 좌석이 없으면 null
let current = null;

async function loadMe() {
    const res = await fetch('/api/auth/me');
    if (res.ok) {
        const me = await res.json();
        document.getElementById('greet-name').textContent = me.name;
    }
}

async function loadCurrent() {
    const res = await fetch('/api/usages/current');

    // 204: 이용 중인 좌석 없음
    if (res.status === 204) {
        current = null;
        usageCard.hidden = true;
        usageTiles.hidden = true;
        usageEmpty.hidden = false;
        document.getElementById('greet-desc').textContent = '오늘은 어디서 공부할까요?';
        return;
    }
    if (!res.ok) {
        return;
    }

    current = await res.json();
    renderUsage();
}

function renderUsage() {
    usageCard.hidden = false;
    usageTiles.hidden = false;
    usageEmpty.hidden = true;
    document.getElementById('greet-desc').textContent = '지금 이용 중인 좌석 현황이에요.';

    document.getElementById('usage-room-name').textContent = current.roomName;
    document.getElementById('usage-room-location').textContent = '· ' + current.roomLocation;
    document.getElementById('usage-seat').textContent = current.seatNo + ' 좌석';
    document.getElementById('usage-until').textContent = formatUntil(new Date(current.endAt));
    document.getElementById('usage-start').textContent = formatKoreanTime(new Date(current.startAt));
    document.getElementById('usage-end').textContent = formatKoreanTime(new Date(current.endAt));
    document.getElementById('usage-extend').textContent = current.extendCount + ' / 2회';
    document.getElementById('usage-close').textContent = formatKoreanTime(todayAt(current.closeTime));
    document.getElementById('map-link').href = '/seats.html?roomId=' + current.roomId;

    updateRemain();
}

// Date -> "오후 8시 30분까지"
function formatUntil(date) {
    const hours = date.getHours();
    const minutes = date.getMinutes();
    return (hours < 12 ? '오전 ' : '오후 ') + (hours % 12 || 12) + '시'
        + (minutes ? ' ' + minutes + '분' : '') + '까지';
}

// 1초마다 남은 시간, 게이지, 연장 버튼 상태를 다시 계산한다
function updateRemain() {
    if (!current) {
        return;
    }

    const startAt = new Date(current.startAt);
    const endAt = new Date(current.endAt);
    const remainMs = endAt - new Date();

    // 게이지: 전체 이용 시간 중 남은 비율
    const ratio = Math.max(0, Math.min(1, remainMs / (endAt - startAt)));
    gaugeValue.setAttribute('stroke-dasharray', (ratio * 100).toFixed(2) + ' 100');

    if (remainMs <= 0) {
        document.getElementById('usage-remain').textContent = '00:00:00';
        setExtendState(false, '곧 자동으로 반납돼요');
        return;
    }
    document.getElementById('usage-remain').textContent = formatRemain(remainMs);

    // 버튼 상태는 안내용. 실제 연장 가능 여부는 서버가 다시 확인한다
    const closeAt = new Date(current.startAt.slice(0, 10) + 'T' + current.closeTime + ':00');
    const openAt = new Date(endAt.getTime() - 30 * 60 * 1000);
    if (current.extendCount >= 2) {
        setExtendState(false, '연장 횟수를 모두 썼어요');
    } else if (endAt >= closeAt) {
        setExtendState(false, '운영 종료까지 이용 중이에요');
    } else if (remainMs > 30 * 60 * 1000) {
        setExtendState(false, formatKoreanTime(openAt) + '부터 가능해요');
    } else {
        setExtendState(true, '지금 연장할 수 있어요');
    }
}

function setExtendState(enabled, text) {
    extendBtn.disabled = !enabled;
    extendDesc.textContent = text;
}

// 밀리초 -> "01:24:30"
function formatRemain(ms) {
    const totalSeconds = Math.floor(ms / 1000);
    const hours = Math.floor(totalSeconds / 3600);
    const minutes = Math.floor((totalSeconds % 3600) / 60);
    const seconds = totalSeconds % 60;
    return [hours, minutes, seconds].map((n) => String(n).padStart(2, '0')).join(':');
}

// 밀리초 -> "2시간 30분"
function formatDuration(ms) {
    const totalMinutes = Math.max(0, Math.floor(ms / 60000));
    const hours = Math.floor(totalMinutes / 60);
    const minutes = totalMinutes % 60;
    if (hours === 0) {
        return minutes + '분';
    }
    return hours + '시간' + (minutes ? ' ' + minutes + '분' : '');
}

extendBtn.addEventListener('click', async () => {
    if (!confirm('2시간 연장할까요?')) {
        return;
    }

    const res = await fetch('/api/usages/' + current.id + '/extend', {
        method: 'POST',
        headers: { 'X-XSRF-TOKEN': getCsrfToken() }
    });

    if (res.ok) {
        current = await res.json();
        renderUsage();
        // 연장으로 종료 시각이 바뀌었으니 종료 임박 배너도 바로 다시 계산한다 (header.js)
        checkEndAlerts();
        alert('종료 예정 시각이 ' + formatKoreanTime(new Date(current.endAt)) + '(으)로 연장되었습니다.');
    } else {
        const error = await res.json().catch(() => ({}));
        alert(error.message || '연장하지 못했습니다. 잠시 후 다시 시도해 주세요.');
        loadCurrent();
    }
});

// 반납은 되돌릴 수 없으므로 확인 팝업을 먼저 띄운다
returnBtn.addEventListener('click', () => {
    document.getElementById('return-seat').textContent = current.seatNo;
    document.getElementById('return-remain').textContent = formatDuration(new Date(current.endAt) - new Date());
    document.getElementById('return-room').textContent = current.roomName + ' ' + current.seatNo;
    document.getElementById('return-time').textContent = formatKoreanTime(new Date(current.startAt)) + ' – 지금';
    returnDialog.returnValue = '';
    returnDialog.showModal();
});

returnDialog.addEventListener('close', async () => {
    if (returnDialog.returnValue !== 'confirm' || !current) {
        return;
    }

    const res = await fetch('/api/usages/' + current.id + '/return', {
        method: 'POST',
        headers: { 'X-XSRF-TOKEN': getCsrfToken() }
    });

    if (!res.ok) {
        const error = await res.json().catch(() => ({}));
        alert(error.message || '반납하지 못했습니다. 잠시 후 다시 시도해 주세요.');
    }
    loadCurrent();
    loadSideRooms();
    loadSideHistory();
    checkEndAlerts();
});

// 오른쪽: 열람실 현황
async function loadSideRooms() {
    const res = await fetch('/api/rooms');
    if (!res.ok) {
        return;
    }

    const rooms = await res.json();
    const list = document.getElementById('side-rooms');
    list.replaceChildren();
    rooms.forEach((room) => {
        const item = document.createElement('li');
        const row = document.createElement(room.active ? 'a' : 'div');
        row.className = 'side-row';
        if (room.active) {
            row.href = '/seats.html?roomId=' + room.id;
        }

        const text = document.createElement('span');
        const name = document.createElement('strong');
        name.textContent = room.name;
        const meta = document.createElement('span');
        meta.textContent = room.location + ' · ' + room.openTime + '–' + room.closeTime;
        text.append(name, meta);

        const badge = document.createElement('span');
        if (room.active) {
            badge.className = 'badge badge-primary';
            badge.textContent = '잔여 ' + room.availableSeats + '석';
        } else {
            badge.className = 'badge badge-locked';
            badge.textContent = '운영 중지';
        }

        row.append(text, badge);
        item.appendChild(row);
        list.appendChild(item);
    });
}

// 오른쪽: 최근 이용 3건
async function loadSideHistory() {
    const res = await fetch('/api/usages/history');
    if (!res.ok) {
        return;
    }

    const history = (await res.json()).slice(0, 3);
    const list = document.getElementById('side-history');
    list.replaceChildren();
    document.getElementById('side-history-empty').hidden = history.length > 0;

    history.forEach((usage) => {
        const item = document.createElement('li');
        item.className = 'side-row';

        const text = document.createElement('span');
        const name = document.createElement('strong');
        name.textContent = usage.roomName + ' ' + usage.seatNo;
        const meta = document.createElement('span');
        const start = new Date(usage.startAt);
        const end = usage.returnedAt ? formatKoreanTime(new Date(usage.returnedAt)) : '지금';
        meta.textContent = (start.getMonth() + 1) + '월 ' + start.getDate() + '일 · '
            + formatKoreanTime(start) + '–' + end;
        text.append(name, meta);

        const status = HISTORY_STATUS[usage.status] || { text: usage.status, className: '' };
        const badge = document.createElement('span');
        badge.className = 'badge ' + status.className;
        badge.textContent = status.text;

        item.append(text, badge);
        list.appendChild(item);
    });
}

loadMe();
loadCurrent();
loadSideRooms();
loadSideHistory();
setInterval(updateRemain, 1000);
// 자동 반납, 관리자 강제 반납 등 서버 쪽 변화를 반영하려고 30초마다 다시 불러온다
setInterval(loadCurrent, 30000);
