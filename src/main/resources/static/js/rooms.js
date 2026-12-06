const roomList = document.getElementById('room-list');
const roomTemplate = document.getElementById('room-template');

async function loadRooms() {
    const res = await fetch('/api/rooms');
    // 401이면 header.js가 로그인 화면으로 보낸다
    if (!res.ok) {
        return;
    }

    const rooms = await res.json();
    roomList.replaceChildren();
    rooms.forEach((room, index) => {
        roomList.appendChild(createRoomCard(room, index));
    });
}

function createRoomCard(room, index) {
    const item = roomTemplate.content.cloneNode(true);
    const card = item.querySelector('.room-card');
    const status = item.querySelector('.room-status');
    const action = item.querySelector('.room-action');
    const bar = item.querySelector('.room-bar span');

    // 아이콘 원 색을 열람실 순서대로 초록, 파랑, 주황으로 돌려 쓴다
    item.querySelector('.room-icon').classList.add('tone-' + ((index % 3) + 1));
    item.querySelector('.room-name').textContent = room.name;
    item.querySelector('.room-location').textContent = room.location;
    item.querySelector('.room-time').textContent = room.openTime + '–' + room.closeTime;
    item.querySelector('.room-total').textContent = room.totalSeats;

    if (room.active) {
        card.href = '/seats.html?roomId=' + room.id;
        status.textContent = '운영 중';
        status.classList.add('badge-primary');
        item.querySelector('.room-remain strong').textContent = room.availableSeats;
        bar.style.width = (room.totalSeats ? Math.round(room.availableSeats / room.totalSeats * 100) : 0) + '%';
        action.textContent = '좌석 보기';
    } else {
        // 운영 중지: href가 없는 a는 눌러도 이동하지 않는다
        card.classList.add('is-inactive');
        status.textContent = '운영 중지';
        status.classList.add('badge-locked');
        item.querySelector('.room-remain strong').textContent = '-';
        bar.style.width = '0';
        action.textContent = '지금은 이용할 수 없어요';
        action.classList.remove('btn-primary');
    }

    return item;
}

loadRooms();
