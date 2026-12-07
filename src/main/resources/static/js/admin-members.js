const memberList = document.getElementById('member-list');
const memberTemplate = document.getElementById('member-template');
const suspendDialog = document.getElementById('suspend-dialog');
const suspendForm = document.getElementById('suspend-form');
const releaseDialog = document.getElementById('release-dialog');
const releaseForm = document.getElementById('release-form');
const actionList = document.getElementById('action-list');
const actionTemplate = document.getElementById('action-template');

let memberData = [];
// 정지 또는 해제 팝업을 연 회원
let targetMemberId = null;

async function loadMembers() {
    const res = await fetch('/api/admin/members');
    if (!res.ok) {
        return;
    }

    memberData = await res.json();
    memberList.replaceChildren();
    memberData.forEach((member) => {
        memberList.appendChild(createRow(member));
    });
}

function createRow(member) {
    const row = memberTemplate.content.cloneNode(true);
    row.querySelector('.member-login-id').textContent = member.loginId;
    row.querySelector('.member-name').textContent = member.name;
    row.querySelector('.member-email').textContent = member.email;
    row.querySelector('.member-created').textContent = member.createdAt.slice(0, 10);

    const badge = row.querySelector('.member-status');
    const manage = row.querySelector('.member-manage');

    // 관리자는 정지할 수 없으므로 버튼 없이 '-'
    if (member.role === 'ADMIN') {
        badge.textContent = '관리자';
        badge.classList.add('badge-info');
        manage.textContent = '-';
        return row;
    }

    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'btn btn-small';
    button.dataset.memberId = member.id;

    if (member.suspended) {
        badge.textContent = '정지 ~ ' + formatDateTime(member.suspendedUntil);
        badge.classList.add('badge-danger');
        button.textContent = '정지 해제';
        button.classList.add('btn-soft');
    } else {
        badge.textContent = '정상';
        badge.classList.add('badge-primary');
        button.textContent = '이용 정지';
        button.classList.add('btn-danger');
    }
    manage.appendChild(button);
    return row;
}

// 조치 종류 -> 화면 글자, 배지 색
const ACTION_TEXT = {
    FORCE_RETURN: '강제 반납',
    SUSPEND: '이용 정지',
    UNSUSPEND: '정지 해제'
};
const ACTION_CLASS = {
    FORCE_RETURN: 'badge-danger',
    SUSPEND: 'badge-warning',
    UNSUSPEND: 'badge-info'
};

async function loadActions() {
    const res = await fetch('/api/admin/members/actions');
    if (!res.ok) {
        return;
    }

    const actions = await res.json();
    actionList.replaceChildren();

    if (actions.length === 0) {
        const row = document.createElement('tr');
        const cell = document.createElement('td');
        cell.colSpan = 5;
        cell.className = 'table-empty';
        cell.textContent = '조치 기록이 없습니다.';
        row.appendChild(cell);
        actionList.appendChild(row);
        return;
    }

    actions.forEach((action) => {
        const row = actionTemplate.content.cloneNode(true);
        row.querySelector('.action-time').textContent = formatDateTime(action.createdAt);

        const badge = row.querySelector('.action-type');
        badge.textContent = ACTION_TEXT[action.actionType] || action.actionType;
        if (action.actionType === 'SUSPEND') {
            badge.textContent += ' ' + action.suspendDays + '일';
        }
        if (ACTION_CLASS[action.actionType]) {
            badge.classList.add(ACTION_CLASS[action.actionType]);
        }

        // 강제 반납이면 어느 좌석이었는지도 보여 준다
        let target = action.memberName + ' (' + action.memberLoginId + ')';
        if (action.seatNo) {
            target += ' · ' + action.roomName + ' ' + action.seatNo;
        }
        row.querySelector('.action-target').textContent = target;
        row.querySelector('.action-reason').textContent = action.reason;
        row.querySelector('.action-admin').textContent = action.adminName;
        actionList.appendChild(row);
    });
}

// "2026-12-08T16:30:00" -> "12-08 16:30"
function formatDateTime(dateTime) {
    return dateTime.slice(5, 10) + ' ' + dateTime.slice(11, 16);
}

// days: 1/3/7/30 이면 정지, 0이면 해제
async function sendSuspend(memberId, days, reason) {
    const res = await fetch('/api/admin/members/' + memberId + '/suspend', {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
            'X-XSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify({ days: days, reason: reason })
    });

    if (!res.ok) {
        const error = await res.json().catch(() => ({}));
        alert(error.message || '처리하지 못했습니다. 잠시 후 다시 시도해 주세요.');
    }
    loadMembers();
    loadActions();
    // 입력값 오류(400)가 아니면 팝업을 닫는다. 400이면 사유를 고쳐 다시 보낼 수 있게 둔다
    return res.status !== 400;
}

memberList.addEventListener('click', (e) => {
    const button = e.target.closest('button');
    if (!button) {
        return;
    }
    const member = memberData.find((m) => String(m.id) === button.dataset.memberId);
    targetMemberId = member.id;

    if (member.suspended) {
        releaseForm.reset();
        document.getElementById('release-member').textContent = member.name + ' (' + member.loginId + ')';
        releaseDialog.showModal();
        return;
    }

    suspendForm.reset();
    document.getElementById('suspend-member').textContent = member.name + ' (' + member.loginId + ')';
    suspendDialog.showModal();
});

document.getElementById('suspend-cancel').addEventListener('click', () => {
    suspendDialog.close();
});

document.getElementById('release-cancel').addEventListener('click', () => {
    releaseDialog.close();
});

suspendForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const days = Number(suspendForm.querySelector('input[name="days"]:checked').value);
    const reason = document.getElementById('suspend-reason').value.trim();
    if (await sendSuspend(targetMemberId, days, reason)) {
        suspendDialog.close();
    }
});

releaseForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const reason = document.getElementById('release-reason').value.trim();
    if (await sendSuspend(targetMemberId, 0, reason)) {
        releaseDialog.close();
    }
});

loadMembers();
loadActions();
