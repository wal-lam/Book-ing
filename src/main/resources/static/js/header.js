// 헤더가 있는 모든 화면에서 사용: 로그인 확인, 이름 표시, 로그아웃, 종료 임박 알림

async function loadHeader() {
    const res = await fetch('/api/auth/me');

    // 로그인하지 않았으면 로그인 화면으로
    if (res.status === 401) {
        location.href = '/login.html';
        return;
    }

    const me = await res.json();
    document.getElementById('header-name').textContent = me.name + ' 님';

    // 종료 임박 알림은 사용자 화면에서만 (관리자 화면 헤더에는 is-admin 클래스가 있다)
    if (!document.querySelector('.header.is-admin')) {
        checkEndAlerts();
        setInterval(checkEndAlerts, 60000);
    }
}

document.getElementById('logout-btn').addEventListener('click', async () => {
    await fetch('/api/auth/logout', {
        method: 'POST',
        headers: {
            'X-XSRF-TOKEN': getCsrfToken()
        }
    });
    location.href = '/login.html';
});

// ---------- 종료 임박 알림 ----------
// 서버는 그대로 두고 /api/usages/current 응답으로 화면에서 계산한다.
// 화면을 옮겨도 같은 알림이 다시 뜨지 않도록, 이미 알린 것과 닫은 것을 localStorage에 적어 둔다.

const ALERT_STORAGE_KEY = 'booking-end-alert';
let alertBanner = null;

async function checkEndAlerts() {
    const res = await fetch('/api/usages/current');

    // 204: 이용 중인 좌석 없음
    if (res.status !== 200) {
        if (alertBanner) {
            alertBanner.hidden = true;
        }
        return;
    }

    const usage = await res.json();
    const items = findAlerts(usage);
    const state = readAlertState(usage.id);

    // 브라우저 알림: 처음 조건에 들어온 알림만 한 번
    items.forEach((item) => {
        if (state.notified.includes(item.key)) {
            return;
        }
        state.notified.push(item.key);
        if ('Notification' in window && Notification.permission === 'granted') {
            // tag가 같으면 탭을 여러 개 열어도 알림이 하나로 합쳐진다
            new Notification('Book-ing', { body: item.message, tag: item.key });
        }
    });
    saveAlertState(state);

    // 배너: 사용자가 닫지 않은 알림 중 가장 급한 것 하나
    const shown = items.find((item) => !state.closed.includes(item.key));
    if (shown) {
        showAlertBanner(usage.id, shown);
    } else if (alertBanner) {
        alertBanner.hidden = true;
    }
}

// 지금 조건에 맞는 알림 목록. 앞에 있을수록 급하다.
// key에 종료 시각을 넣어서, 연장으로 종료 시각이 바뀌면 다른 알림으로 보고 다시 알린다.
function findAlerts(usage) {
    const now = new Date();
    const endAt = new Date(usage.endAt);
    const closeAt = new Date(usage.startAt.slice(0, 10) + 'T' + usage.closeTime + ':00');
    const remainMin = (endAt - now) / 60000;
    const closeRemainMin = (closeAt - now) / 60000;
    const items = [];

    if (remainMin > 0 && remainMin <= 10) {
        items.push({
            key: usage.id + '-END10-' + usage.endAt,
            message: '이용 종료까지 ' + Math.ceil(remainMin) + '분 남았어요. ' + formatKoreanTime(endAt) + '에 자동으로 반납됩니다.'
        });
    } else if (remainMin > 0 && remainMin <= 30 && usage.extendCount < 2 && endAt < closeAt) {
        // 연장할 수 있을 때만 (횟수가 남았고, 운영 종료 시각까지 쓰는 중이 아닐 때)
        items.push({
            key: usage.id + '-END30-' + usage.endAt,
            message: '이용 종료까지 ' + Math.ceil(remainMin) + '분 남았어요. 내 이용 현황에서 2시간 연장할 수 있어요.'
        });
    }

    if (closeRemainMin > 0 && closeRemainMin <= 60) {
        items.push({
            key: usage.id + '-CLOSE60-' + usage.closeTime,
            message: '열람실이 ' + formatKoreanTime(closeAt) + '에 운영을 마칩니다. ' + Math.ceil(closeRemainMin) + '분 남았어요.'
        });
    }
    return items;
}

// 저장된 기록이 다른 이용 건이면 새로 시작한다
function readAlertState(usageId) {
    const saved = JSON.parse(localStorage.getItem(ALERT_STORAGE_KEY) || 'null');
    if (!saved || saved.usageId !== usageId) {
        return { usageId: usageId, notified: [], closed: [] };
    }
    return saved;
}

function saveAlertState(state) {
    localStorage.setItem(ALERT_STORAGE_KEY, JSON.stringify(state));
}

function showAlertBanner(usageId, item) {
    if (!alertBanner) {
        alertBanner = createAlertBanner();
    }
    alertBanner.dataset.usageId = usageId;
    alertBanner.dataset.key = item.key;
    alertBanner.querySelector('.end-alert-text').textContent = item.message;
    alertBanner.hidden = false;
}

// 배너는 처음 필요할 때 한 번만 만들어 본문 맨 위에 넣는다 (HTML 파일마다 넣지 않으려고)
function createAlertBanner() {
    const banner = document.createElement('div');
    banner.className = 'end-alert';
    banner.setAttribute('role', 'status');

    const text = document.createElement('p');
    text.className = 'end-alert-text';

    // 브라우저 알림 권한은 사용자가 버튼을 눌렀을 때만 요청한다. 아직 묻지 않았을 때만 버튼을 보여 준다
    const permitBtn = document.createElement('button');
    permitBtn.type = 'button';
    permitBtn.className = 'btn btn-outline btn-small';
    permitBtn.textContent = '브라우저 알림 받기';
    permitBtn.hidden = !('Notification' in window) || Notification.permission !== 'default';
    permitBtn.addEventListener('click', async () => {
        await Notification.requestPermission();
        permitBtn.hidden = true;
    });

    const closeBtn = document.createElement('button');
    closeBtn.type = 'button';
    closeBtn.className = 'btn btn-outline btn-small';
    closeBtn.textContent = '닫기';
    closeBtn.addEventListener('click', () => {
        const state = readAlertState(Number(banner.dataset.usageId));
        state.closed.push(banner.dataset.key);
        saveAlertState(state);
        banner.hidden = true;
    });

    banner.append(text, permitBtn, closeBtn);
    document.querySelector('main').prepend(banner);
    return banner;
}

loadHeader();
