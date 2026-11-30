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
    rooms.forEach((room) => {
        roomList.appendChild(createRoomCard(room));
    });
}

function createRoomCard(room) {
    const item = roomTemplate.content.cloneNode(true);
    const card = item.querySelector('.room-card');

    item.querySelector('.room-name').textContent = room.name;
    item.querySelector('.room-location').textContent = room.location;
    item.querySelector('.room-time').textContent = room.openTime + ' ~ ' + room.closeTime;
    item.querySelector('.room-total').textContent = room.totalSeats;

    if (room.active) {
        card.href = '/seats.html?roomId=' + room.id;
        item.querySelector('.room-remain strong').textContent = room.availableSeats;
    } else {
        // 운영 중지: href가 없는 a는 눌러도 이동하지 않는다
        card.classList.add('is-inactive');
        item.querySelector('.badge').hidden = false;
        item.querySelector('.room-remain strong').textContent = '-';
    }

    return item;
}

loadRooms();
