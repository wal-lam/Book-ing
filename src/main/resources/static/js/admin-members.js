const memberList = document.getElementById('member-list');
const memberTemplate = document.getElementById('member-template');
const suspendDialog = document.getElementById('suspend-dialog');
const suspendForm = document.getElementById('suspend-form');

let memberData = [];
// 정지 팝업을 연 회원
let suspendMemberId = null;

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

// "2026-12-08T16:30:00" -> "12-08 16:30"
function formatDateTime(dateTime) {
    return dateTime.slice(5, 10) + ' ' + dateTime.slice(11, 16);
}

// days: 1/3/7/30 이면 정지, 0이면 해제
async function sendSuspend(memberId, days) {
    const res = await fetch('/api/admin/members/' + memberId + '/suspend', {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
            'X-XSRF-TOKEN': getCsrfToken()
        },
        body: JSON.stringify({ days: days })
    });

    if (!res.ok) {
        const error = await res.json().catch(() => ({}));
        alert(error.message || '처리하지 못했습니다. 잠시 후 다시 시도해 주세요.');
    }
    loadMembers();
    return res.ok;
}

memberList.addEventListener('click', (e) => {
    const button = e.target.closest('button');
    if (!button) {
        return;
    }
    const member = memberData.find((m) => String(m.id) === button.dataset.memberId);

    if (member.suspended) {
        if (confirm(member.name + ' (' + member.loginId + ') 회원의 이용 정지를 해제할까요?')) {
            sendSuspend(member.id, 0);
        }
        return;
    }

    suspendMemberId = member.id;
    suspendForm.reset();
    document.getElementById('suspend-member').textContent = member.name + ' (' + member.loginId + ')';
    suspendDialog.showModal();
});

document.getElementById('suspend-cancel').addEventListener('click', () => {
    suspendDialog.close();
});

suspendForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const days = Number(suspendForm.querySelector('input[name="days"]:checked').value);
    const ok = await sendSuspend(suspendMemberId, days);
    if (ok) {
        suspendDialog.close();
    }
});

loadMembers();
