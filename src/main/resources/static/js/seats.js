const STATUS_TEXT = {
    AVAILABLE: '빈 자리',
    IN_USE: '사용 중',
    MINE: '내 자리',
    INACTIVE: '사용 중지'
};

const roomId = new URLSearchParams(location.search).get('roomId');
const seatMap = document.getElementById('seat-map');
const assignForm = document.getElementById('assign-form');
const panelEmpty = document.getElementById('panel-empty');
const assignError = document.getElementById('assign-error');
const assignBtn = document.getElementById('assign-btn');

// 열람실 정보(운영 종료 시각 계산용)와 선택한 좌석
let room = null;
let selected = null; // { id, seatNo }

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

    room = await res.json();
    document.getElementById('room-name').textContent = room.name;
    document.getElementById('room-info').textContent =
        room.location + ' · ' + room.openTime + '–' + room.closeTime;

    renderSeats(room.seats);
    document.getElementById('updated-time').textContent = new Date().toLocaleTimeString('ko-KR', { hour12: false });
}

function renderSeats(seats) {
    seatMap.replaceChildren();
    let available = 0;
    let selectedStillFree = false;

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

        if (seat.status === 'AVAILABLE') {
            available++;
            if (selected && String(seat.id) === selected.id) {
                selectedStillFree = true;
                markSelected(button);
            }
        } else {
            // 빈 자리만 누를 수 있다
            button.disabled = true;
        }

        seatMap.appendChild(button);
    });

    document.getElementById('room-remain').textContent = available;

    // 고른 좌석에 그사이 다른 사람이 앉았으면 선택을 푼다
    if (selected && !selectedStillFree) {
        clearSelection();
        showError('선택한 좌석이 방금 사용 중이 되었어요. 다른 좌석을 골라 주세요.');
    }
}

function markSelected(button) {
    button.classList.add('is-selected');
    button.setAttribute('aria-pressed', 'true');
}

function clearSelection() {
    selected = null;
    assignForm.hidden = true;
    panelEmpty.hidden = false;
}

function showError(message) {
    assignError.textContent = message;
    assignError.hidden = false;
}

// 이용 시간을 고를 때마다 종료 시각 미리보기를 다시 계산한다
function updatePreview() {
    if (!selected || !room) {
        return;
    }
    const hours = Number(assignForm.querySelector('input[name="hours"]:checked').value);
    const now = new Date();
    const closeAt = todayAt(room.closeTime);
    let endAt = new Date(now.getTime() + hours * 60 * 60 * 1000);
    const capped = endAt > closeAt;
    if (capped) {
        endAt = closeAt;
    }

    document.getElementById('panel-start').textContent = '지금 (' + formatKoreanTime(now) + ')';
    document.getElementById('panel-end').textContent = formatKoreanTime(endAt);
    document.getElementById('panel-close').textContent = formatKoreanTime(closeAt);
    document.getElementById('panel-capped').hidden = !capped;
}

// 좌석 버튼은 10초마다 새로 그려지므로, 버튼마다가 아니라 배치도 한 곳에서 클릭을 받는다
seatMap.addEventListener('click', (e) => {
    const button = e.target.closest('.seat');
    if (!button || button.disabled) {
        return;
    }

    seatMap.querySelectorAll('.is-selected').forEach((el) => {
        el.classList.remove('is-selected');
        el.removeAttribute('aria-pressed');
    });
    markSelected(button);

    selected = { id: button.dataset.seatId, seatNo: button.textContent };
    document.getElementById('panel-seat-no').textContent = selected.seatNo;
    assignBtn.textContent = selected.seatNo + ' 배정받기';
    assignError.hidden = true;
    panelEmpty.hidden = true;
    assignForm.hidden = false;
    updatePreview();
});

assignForm.addEventListener('change', updatePreview);

assignForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!selected) {
        return;
    }

    const hours = assignForm.querySelector('input[name="hours"]:checked').value;
    assignBtn.disabled = true;
    assignError.hidden = true;

    const res = await fetch('/api/usages', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-XSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify({ seatId: Number(selected.id), hours: Number(hours) })
    });

    assignBtn.disabled = false;

    if (res.ok) {
        // 배정되면 내 이용 현황에서 남은 시간을 바로 보여 준다
        location.href = '/my-usage.html';
        return;
    }

    // 그사이 다른 사람이 먼저 앉은 경우, 이미 이용 중인 경우 등
    const error = await res.json().catch(() => ({}));
    showError(error.message || '좌석을 배정하지 못했습니다. 잠시 후 다시 시도해 주세요.');
    loadSeatMap();
});

loadSeatMap();
// 다른 사람의 배정, 반납이 보이도록 10초마다 다시 불러온다
setInterval(loadSeatMap, 10000);
// 시간이 흐르면 종료 시각 미리보기도 바뀐다
setInterval(updatePreview, 30000);
