const STATUS_TEXT = {
    AVAILABLE: '빈 자리',
    IN_USE: '사용 중',
    MINE: '내 자리',
    INACTIVE: '사용 중지'
};

const roomId = new URLSearchParams(location.search).get('roomId');
const seatMap = document.getElementById('seat-map');

async function loadSeatMap() {
    const res = await fetch('/api/rooms/' + roomId + '/seats');

    // 401은 header.js가 처리. 없는 열람실이면 목록으로 돌려보낸다
    if (res.status === 404) {
        alert('존재하지 않는 열람실입니다.');
        location.href = '/rooms.html';
        return;
    }
    if (!res.ok) {
        return;
    }

    const room = await res.json();
    document.getElementById('room-name').textContent = room.name;
    document.getElementById('room-info').textContent =
        room.location + ' · ' + room.openTime + ' ~ ' + room.closeTime;

    renderSeats(room.seats);
    document.getElementById('updated-time').textContent = new Date().toLocaleTimeString('ko-KR', { hour12: false });
}

function renderSeats(seats) {
    seatMap.replaceChildren();

    seats.forEach((seat) => {
        const button = document.createElement('button');
        button.type = 'button';
        // IN_USE -> seat-in-use 처럼 상태 이름을 클래스 이름으로 바꾼다
        button.className = 'seat seat-' + seat.status.toLowerCase().replace('_', '-');
        button.style.gridColumn = seat.posX;
        button.style.gridRow = seat.posY;
        button.textContent = seat.seatNo;
        button.dataset.seatId = seat.id;
        button.setAttribute('aria-label', seat.seatNo + ' ' + STATUS_TEXT[seat.status]);

        // 빈 자리만 누를 수 있다
        if (seat.status !== 'AVAILABLE') {
            button.disabled = true;
        }

        seatMap.appendChild(button);
    });
}

// 좌석 선택 팝업
const assignDialog = document.getElementById('assign-dialog');
const assignForm = document.getElementById('assign-form');
let selectedSeatId = null;

// 좌석 버튼은 10초마다 새로 그려지므로, 버튼마다가 아니라 배치도 한 곳에서 클릭을 받는다
seatMap.addEventListener('click', (e) => {
    const button = e.target.closest('.seat');
    if (!button || button.disabled) {
        return;
    }
    selectedSeatId = button.dataset.seatId;
    document.getElementById('dialog-seat-no').textContent = button.textContent;
    assignDialog.showModal();
});

document.getElementById('dialog-cancel').addEventListener('click', () => {
    assignDialog.close();
});

assignForm.addEventListener('submit', async (e) => {
    e.preventDefault();

    const hours = assignForm.querySelector('input[name="hours"]:checked').value;
    const submitBtn = assignForm.querySelector('button[type="submit"]');
    submitBtn.disabled = true;

    const res = await fetch('/api/usages', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-XSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify({ seatId: Number(selectedSeatId), hours: Number(hours) })
    });

    submitBtn.disabled = false;
    assignDialog.close();

    if (res.ok) {
        const usage = await res.json();
        alert(usage.seatNo + ' 좌석 이용을 시작했습니다. 종료 예정 ' + usage.endAt);
    } else {
        // 그사이 다른 사람이 먼저 앉은 경우 등
        const error = await res.json().catch(() => ({}));
        alert(error.message || '좌석을 배정하지 못했습니다. 잠시 후 다시 시도해 주세요.');
    }
    loadSeatMap();
});

loadSeatMap();
// 다른 사람의 배정, 반납이 보이도록 10초마다 다시 불러온다
setInterval(loadSeatMap, 10000);
