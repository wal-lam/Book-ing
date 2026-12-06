// 위쪽: 열람실 등록·수정 / 아래쪽: 선택한 열람실의 좌석 추가·수정·사용 중지
const roomTableBody = document.getElementById('room-list');
const roomRowTemplate = document.getElementById('room-row-template');
const roomDialog = document.getElementById('room-dialog');
const roomForm = document.getElementById('room-form');

// 수정 팝업을 채울 때 다시 요청하지 않도록 목록을 들고 있는다
let roomData = [];
// 수정 중인 열람실 id. 등록이면 null
let editingRoomId = null;

async function loadRoomTable() {
    const res = await fetch('/api/rooms');
    if (!res.ok) {
        return;
    }

    roomData = await res.json();
    roomTableBody.replaceChildren();
    roomData.forEach((room) => {
        const row = roomRowTemplate.content.cloneNode(true);
        row.querySelector('.room-name').textContent = room.name;
        row.querySelector('.room-location').textContent = room.location;
        row.querySelector('.room-time').textContent = room.openTime + ' ~ ' + room.closeTime;
        row.querySelector('.room-seats').textContent = room.totalSeats + '석';

        const badge = row.querySelector('.room-status');
        if (room.active) {
            badge.textContent = '운영 중';
            badge.classList.add('badge-primary');
        } else {
            badge.textContent = '운영 중지';
            badge.classList.add('badge-locked');
        }

        row.querySelector('button').dataset.roomId = room.id;
        roomTableBody.appendChild(row);
    });

    fillRoomSelect();
}

// 좌석 구역의 열람실 선택 상자. 열람실을 등록·수정한 뒤에도 고르던 열람실을 유지한다
function fillRoomSelect() {
    const selected = roomSelect.value;
    roomSelect.replaceChildren();
    roomData.forEach((room) => {
        const option = document.createElement('option');
        option.value = room.id;
        option.textContent = room.active ? room.name : room.name + ' (운영 중지)';
        roomSelect.appendChild(option);
    });
    if (selected) {
        roomSelect.value = selected;
    }
    loadSeats();
}

// 등록이면 빈 칸, 수정이면 기존 값을 채워 팝업을 연다
function openRoomDialog(room) {
    roomForm.reset();
    if (room) {
        editingRoomId = room.id;
        document.getElementById('room-dialog-title').textContent = '열람실 수정';
        document.getElementById('room-name').value = room.name;
        document.getElementById('room-location').value = room.location;
        document.getElementById('room-open').value = room.openTime;
        document.getElementById('room-close').value = room.closeTime;
        document.getElementById('room-inactive').checked = !room.active;
    } else {
        editingRoomId = null;
        document.getElementById('room-dialog-title').textContent = '열람실 등록';
    }
    roomDialog.showModal();
}

document.getElementById('room-add-btn').addEventListener('click', () => {
    openRoomDialog(null);
});

roomTableBody.addEventListener('click', (e) => {
    const button = e.target.closest('button');
    if (!button) {
        return;
    }
    const room = roomData.find((r) => String(r.id) === button.dataset.roomId);
    openRoomDialog(room);
});

document.getElementById('room-dialog-cancel').addEventListener('click', () => {
    roomDialog.close();
});

roomForm.addEventListener('submit', async (e) => {
    e.preventDefault();

    const body = {
        name: document.getElementById('room-name').value.trim(),
        location: document.getElementById('room-location').value.trim(),
        openTime: document.getElementById('room-open').value,
        closeTime: document.getElementById('room-close').value,
        // 화면은 "운영 중지" 체크박스, API는 active(운영 중 여부)라 반대로 넣는다
        active: !document.getElementById('room-inactive').checked
    };

    const url = editingRoomId ? '/api/admin/rooms/' + editingRoomId : '/api/admin/rooms';
    const res = await fetch(url, {
        method: editingRoomId ? 'PUT' : 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-XSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify(body)
    });

    if (res.ok) {
        roomDialog.close();
        alert(editingRoomId ? '수정되었습니다.' : '등록되었습니다.');
        loadRoomTable();
    } else {
        // 팝업은 닫지 않아 입력값을 고쳐 다시 저장할 수 있다
        const error = await res.json().catch(() => ({}));
        alert(error.message || '저장하지 못했습니다. 잠시 후 다시 시도해 주세요.');
    }
});

// ---------- 좌석 ----------
const roomSelect = document.getElementById('room-select');
const seatMap = document.getElementById('seat-map');
const seatTableBody = document.getElementById('seat-list');
const seatRowTemplate = document.getElementById('seat-row-template');
const seatDialog = document.getElementById('seat-dialog');
const seatForm = document.getElementById('seat-form');

let seatData = [];
// 수정 중인 좌석 id. 추가면 null
let editingSeatId = null;

async function loadSeats() {
    if (!roomSelect.value) {
        return;
    }

    const res = await fetch('/api/admin/rooms/' + roomSelect.value + '/seats');
    if (!res.ok) {
        return;
    }

    seatData = await res.json();
    renderSeatMap();
    renderSeatTable();
}

// 배치 미리보기: 좌석 위치를 눈으로 확인하는 용도라 사용 가능/사용 중지만 표시한다
function renderSeatMap() {
    seatMap.replaceChildren();
    seatData.forEach((seat) => {
        const span = document.createElement('span');
        span.className = 'seat ' + (seat.active ? 'seat-available' : 'seat-inactive');
        span.style.gridColumn = seat.posX;
        span.style.gridRow = seat.posY;
        span.textContent = seat.seatNo;
        seatMap.appendChild(span);
    });
}

function renderSeatTable() {
    seatTableBody.replaceChildren();
    seatData.forEach((seat) => {
        const row = seatRowTemplate.content.cloneNode(true);
        row.querySelector('.seat-no').textContent = seat.seatNo;
        row.querySelector('.seat-x').textContent = seat.posX;
        row.querySelector('.seat-y').textContent = seat.posY;

        const badge = row.querySelector('.seat-status');
        const activeBtn = row.querySelector('[data-action="active"]');
        if (seat.active) {
            badge.textContent = '사용 가능';
            badge.classList.add('badge-primary');
            activeBtn.textContent = '사용 중지';
            activeBtn.classList.add('btn-danger');
        } else {
            badge.textContent = '사용 중지';
            badge.classList.add('badge-danger');
            activeBtn.textContent = '사용 재개';
            activeBtn.classList.add('btn-soft');
        }

        row.querySelectorAll('button').forEach((button) => {
            button.dataset.seatId = seat.id;
        });
        seatTableBody.appendChild(row);
    });
}

function openSeatDialog(seat) {
    seatForm.reset();
    if (seat) {
        editingSeatId = seat.id;
        document.getElementById('seat-dialog-title').textContent = '좌석 수정';
        document.getElementById('seat-no').value = seat.seatNo;
        document.getElementById('seat-x').value = seat.posX;
        document.getElementById('seat-y').value = seat.posY;
    } else {
        editingSeatId = null;
        document.getElementById('seat-dialog-title').textContent = '좌석 추가';
    }
    seatDialog.showModal();
}

roomSelect.addEventListener('change', loadSeats);

document.getElementById('seat-add-btn').addEventListener('click', () => {
    openSeatDialog(null);
});

document.getElementById('seat-dialog-cancel').addEventListener('click', () => {
    seatDialog.close();
});

seatTableBody.addEventListener('click', async (e) => {
    const button = e.target.closest('button');
    if (!button) {
        return;
    }
    const seat = seatData.find((s) => String(s.id) === button.dataset.seatId);

    if (button.dataset.action === 'edit') {
        openSeatDialog(seat);
        return;
    }

    // 사용 중지 <-> 사용 재개
    const nextActive = !seat.active;
    const message = nextActive
        ? seat.seatNo + ' 좌석을 다시 사용할 수 있게 할까요?'
        : seat.seatNo + ' 좌석을 사용 중지할까요?\n이용 중인 사람은 남은 시간까지 이용하고, 연장은 할 수 없습니다.';
    if (!confirm(message)) {
        return;
    }

    const res = await fetch('/api/admin/seats/' + seat.id + '/active', {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
            'X-XSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify({ active: nextActive })
    });
    if (!res.ok) {
        const error = await res.json().catch(() => ({}));
        alert(error.message || '변경하지 못했습니다. 잠시 후 다시 시도해 주세요.');
    }
    loadSeats();
});

seatForm.addEventListener('submit', async (e) => {
    e.preventDefault();

    const body = {
        roomId: Number(roomSelect.value),
        seatNo: document.getElementById('seat-no').value.trim(),
        posX: Number(document.getElementById('seat-x').value),
        posY: Number(document.getElementById('seat-y').value)
    };

    const url = editingSeatId ? '/api/admin/seats/' + editingSeatId : '/api/admin/seats';
    const res = await fetch(url, {
        method: editingSeatId ? 'PUT' : 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-XSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify(body)
    });

    if (res.ok) {
        seatDialog.close();
        // 좌석 수가 바뀌므로 열람실 표도 다시 불러온다 (좌석 목록도 함께 갱신됨)
        loadRoomTable();
    } else {
        const error = await res.json().catch(() => ({}));
        alert(error.message || '저장하지 못했습니다. 잠시 후 다시 시도해 주세요.');
    }
});

loadRoomTable();
