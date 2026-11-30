const usageCard = document.getElementById('usage-card');
const usageEmpty = document.getElementById('usage-empty');
const extendBtn = document.getElementById('extend-btn');
const returnBtn = document.getElementById('return-btn');
const extendHint = document.getElementById('extend-hint');

const DEFAULT_HINT = '연장은 종료 30분 전부터 가능합니다. (1회 2시간)';

// 현재 이용 정보. 이용 중인 좌석이 없으면 null
let current = null;

async function loadCurrent() {
    const res = await fetch('/api/usages/current');

    // 204: 이용 중인 좌석 없음
    if (res.status === 204) {
        current = null;
        usageCard.hidden = true;
        usageEmpty.hidden = false;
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
    usageEmpty.hidden = true;

    document.getElementById('usage-room').textContent = current.roomName + ' · ' + current.roomLocation;
    document.getElementById('usage-seat').textContent = current.seatNo + ' 좌석';
    document.getElementById('usage-start').textContent = formatTime(current.startAt);
    document.getElementById('usage-end').textContent = formatTime(current.endAt);
    document.getElementById('usage-extend').textContent = current.extendCount + ' / 2회';
    document.getElementById('usage-close').textContent = current.closeTime;

    updateRemain();
}

// "2026-11-30T13:30:00" -> "13:30"
function formatTime(dateTime) {
    return dateTime.slice(11, 16);
}

// 1초마다 남은 시간과 연장 버튼 상태를 다시 계산한다
function updateRemain() {
    if (!current) {
        return;
    }

    const endAt = new Date(current.endAt);
    const remainMs = endAt - new Date();

    if (remainMs <= 0) {
        document.getElementById('usage-remain').textContent = '00:00:00';
        extendBtn.disabled = true;
        extendHint.textContent = '이용 시간이 끝났습니다. 곧 자동으로 반납됩니다.';
        return;
    }
    document.getElementById('usage-remain').textContent = formatRemain(remainMs);

    // 버튼 상태는 안내용. 실제 연장 가능 여부는 서버가 다시 확인한다
    const closeAt = new Date(current.startAt.slice(0, 10) + 'T' + current.closeTime + ':00');
    if (current.extendCount >= 2) {
        extendBtn.disabled = true;
        extendHint.textContent = '연장 횟수를 모두 사용했습니다.';
    } else if (endAt >= closeAt) {
        extendBtn.disabled = true;
        extendHint.textContent = '운영 종료 시각까지 이용 중이라 연장할 수 없습니다.';
    } else {
        extendBtn.disabled = remainMs > 30 * 60 * 1000;
        extendHint.textContent = DEFAULT_HINT;
    }
}

// 밀리초 -> "01:24:30"
function formatRemain(ms) {
    const totalSeconds = Math.floor(ms / 1000);
    const hours = Math.floor(totalSeconds / 3600);
    const minutes = Math.floor((totalSeconds % 3600) / 60);
    const seconds = totalSeconds % 60;
    return [hours, minutes, seconds].map((n) => String(n).padStart(2, '0')).join(':');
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
        alert('종료 예정 시각이 ' + formatTime(current.endAt) + '(으)로 연장되었습니다.');
    } else {
        const error = await res.json().catch(() => ({}));
        alert(error.message || '연장하지 못했습니다. 잠시 후 다시 시도해 주세요.');
        loadCurrent();
    }
});

returnBtn.addEventListener('click', async () => {
    if (!confirm('좌석을 반납할까요?')) {
        return;
    }

    const res = await fetch('/api/usages/' + current.id + '/return', {
        method: 'POST',
        headers: { 'X-XSRF-TOKEN': getCsrfToken() }
    });

    if (res.ok) {
        alert('반납되었습니다.');
    } else {
        const error = await res.json().catch(() => ({}));
        alert(error.message || '반납하지 못했습니다. 잠시 후 다시 시도해 주세요.');
    }
    loadCurrent();
});

loadCurrent();
setInterval(updateRemain, 1000);
// 자동 반납, 관리자 강제 반납 등 서버 쪽 변화를 반영하려고 30초마다 다시 불러온다
setInterval(loadCurrent, 30000);
