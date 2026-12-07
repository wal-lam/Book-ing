const roomSelect = document.getElementById('room-select');
const seatMap = document.getElementById('seat-map');
const usageList = document.getElementById('usage-list');
const usageTemplate = document.getElementById('usage-template');
const forceDialog = document.getElementById('force-dialog');
const forceForm = document.getElementById('force-form');

// 강제 반납 팝업을 연 이용 기록 id
let forceUsageId = null;

// 셀렉트 상자에 열람실 목록을 채운 뒤 첫 번째 열람실 현황을 불러온다
async function loadRooms() {
    const res = await fetch('/api/rooms');
    if (!res.ok) {
        return;
    }

    const rooms = await res.json();
    rooms.forEach((room) => {
        const option = document.createElement('option');
        option.value = room.id;
        option.textContent = room.active ? room.name : room.name + ' (운영 중지)';
        roomSelect.appendChild(option);
    });
    loadStatus();
}

async function loadStatus() {
    if (!roomSelect.value) {
        return;
    }

    const res = await fetch('/api/admin/rooms/' + roomSelect.value + '/status');
    if (!res.ok) {
        return;
    }

    const data = await res.json();
    renderStats(data.room.seats);
    renderSeats(data.room.seats);
    renderUsages(data.usages);
    document.getElementById('updated-time').textContent = new Date().toLocaleTimeString('ko-KR', { hour12: false });
}

function renderStats(seats) {
    let inUse = 0;
    let available = 0;
    let inactive = 0;
    seats.forEach((seat) => {
        if (seat.status === 'IN_USE') inUse++;
        else if (seat.status === 'AVAILABLE') available++;
        else inactive++;
    });

    document.getElementById('stat-total').textContent = seats.length;
    document.getElementById('stat-in-use').textContent = inUse;
    document.getElementById('stat-available').textContent = available;
    document.getElementById('stat-inactive').textContent = inactive;
}

// 관리자 배치도는 보기 전용이라 button이 아닌 span으로 그린다
function renderSeats(seats) {
    seatMap.replaceChildren();

    seats.forEach((seat) => {
        const span = document.createElement('span');
        span.className = 'seat seat-' + seat.status.toLowerCase().replace('_', '-');
        span.style.gridColumn = seat.posX;
        span.style.gridRow = seat.posY;
        span.textContent = seat.seatNo;
        seatMap.appendChild(span);
    });
}

function renderUsages(usages) {
    usageList.replaceChildren();
    document.getElementById('usage-count').textContent = usages.length;

    if (usages.length === 0) {
        const row = document.createElement('tr');
        const cell = document.createElement('td');
        cell.colSpan = 6;
        cell.className = 'table-empty';
        cell.textContent = '이용 중인 좌석이 없습니다.';
        row.appendChild(cell);
        usageList.appendChild(row);
        return;
    }

    usages.forEach((usage) => {
        const row = usageTemplate.content.cloneNode(true);
        row.querySelector('.usage-seat').textContent = usage.seatNo;
        const member = row.querySelector('.usage-member');
        const name = document.createElement('strong');
        name.textContent = usage.memberName;
        const loginId = document.createElement('span');
        loginId.className = 'usage-login-id';
        loginId.textContent = usage.loginId;
        member.append(name, ' ', loginId);

        row.querySelector('.usage-start').textContent = formatTime(usage.startAt);
        row.querySelector('.usage-end').textContent = formatTime(usage.endAt);

        // 종료 30분 안쪽이면 남은 분을 같이 보여 준다
        const remainMin = Math.ceil((new Date(usage.endAt) - new Date()) / 60000);
        if (remainMin > 0 && remainMin <= 30) {
            row.querySelector('.usage-soon').textContent = remainMin + '분 남음';
        }
        row.querySelector('.usage-extend').textContent = usage.extendCount + '회';

        const button = row.querySelector('button');
        button.dataset.usageId = usage.id;
        button.dataset.seatNo = usage.seatNo;
        button.dataset.memberName = usage.memberName;
        usageList.appendChild(row);
    });
}

// "2026-11-30T13:30:00" -> "13:30"
function formatTime(dateTime) {
    return dateTime.slice(11, 16);
}

// 표는 10초마다 새로 그려지므로 tbody 한 곳에서 클릭을 받는다
usageList.addEventListener('click', (e) => {
    const button = e.target.closest('button');
    if (!button) {
        return;
    }

    forceUsageId = button.dataset.usageId;
    forceForm.reset();
    document.getElementById('force-target').textContent = button.dataset.seatNo + ' 좌석 ' + button.dataset.memberName;
    forceDialog.showModal();
});

document.getElementById('force-cancel').addEventListener('click', () => {
    forceDialog.close();
});

forceForm.addEventListener('submit', async (e) => {
    e.preventDefault();

    const res = await fetch('/api/admin/usages/' + forceUsageId + '/force-return', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-XSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify({ reason: document.getElementById('force-reason').value.trim() })
    });

    if (res.ok) {
        forceDialog.close();
        alert('강제 반납되었습니다.');
    } else {
        // 그사이 이용자가 직접 반납했거나 자동 반납된 경우 등
        const error = await res.json().catch(() => ({}));
        alert(error.message || '강제 반납하지 못했습니다. 잠시 후 다시 시도해 주세요.');
        if (res.status !== 400) {
            forceDialog.close();
        }
    }
    loadStatus();
});

roomSelect.addEventListener('change', loadStatus);

loadRooms();
setInterval(loadStatus, 10000);
