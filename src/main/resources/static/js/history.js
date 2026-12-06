const historyWrap = document.getElementById('history-wrap');
const historyEmpty = document.getElementById('history-empty');
const historyList = document.getElementById('history-list');
const historyTemplate = document.getElementById('history-template');

// 상태 코드 -> 화면에 보일 글자, 배지 색
const STATUS_TEXT = {
    IN_USE: '이용 중',
    RETURNED: '반납',
    AUTO_RETURNED: '자동 반납',
    FORCE_RETURNED: '강제 반납'
};
const STATUS_CLASS = {
    IN_USE: 'badge-primary',
    RETURNED: 'badge-info',
    AUTO_RETURNED: 'badge-warning',
    FORCE_RETURNED: 'badge-danger'
};

async function loadHistory() {
    const res = await fetch('/api/usages/history');
    if (!res.ok) {
        return;
    }

    const list = await res.json();
    if (list.length === 0) {
        historyWrap.hidden = true;
        historyEmpty.hidden = false;
        return;
    }

    historyList.textContent = '';
    list.forEach((usage) => {
        historyList.appendChild(createRow(usage));
    });
    historyWrap.hidden = false;
    historyEmpty.hidden = true;
}

function createRow(usage) {
    const row = historyTemplate.content.cloneNode(true);

    // 이용 중이면 아직 반납 시각이 없다
    const endText = usage.returnedAt ? formatTime(usage.returnedAt) : '이용 중';

    row.querySelector('.history-date').textContent = formatDate(usage.startAt);
    row.querySelector('.history-room').textContent = usage.roomName;
    row.querySelector('.history-seat').textContent = usage.seatNo;
    row.querySelector('.history-time').textContent = formatTime(usage.startAt) + ' – ' + endText;
    row.querySelector('.history-extend').textContent = usage.extendCount + '회';

    const badge = row.querySelector('.history-status');
    badge.textContent = STATUS_TEXT[usage.status] || usage.status;
    if (STATUS_CLASS[usage.status]) {
        badge.classList.add(STATUS_CLASS[usage.status]);
    }
    return row;
}

// "2026-12-05T13:30:00" -> "12월 5일 (토)"
function formatDate(dateTime) {
    const date = new Date(dateTime);
    const weekday = '일월화수목금토'[date.getDay()];
    return (date.getMonth() + 1) + '월 ' + date.getDate() + '일 (' + weekday + ')';
}

// "2026-11-30T13:30:00" -> "13:30"
function formatTime(dateTime) {
    return dateTime.slice(11, 16);
}

loadHistory();
