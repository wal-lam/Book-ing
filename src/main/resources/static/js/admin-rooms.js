// 열람실 등록·수정 (좌석 관리는 9-2에서 추가)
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
        } else {
            badge.textContent = '운영 중지';
            badge.classList.add('badge-danger');
        }

        row.querySelector('button').dataset.roomId = room.id;
        roomTableBody.appendChild(row);
    });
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

loadRoomTable();
