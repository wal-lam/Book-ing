// 쿠키에서 CSRF 토큰을 꺼낸다. POST/PUT 요청 헤더에 담아 보낼 때 사용
function getCsrfToken() {
    const cookies = document.cookie.split('; ');
    for (const cookie of cookies) {
        const [name, value] = cookie.split('=');
        if (name === 'XSRF-TOKEN') {
            return decodeURIComponent(value);
        }
    }
    return '';
}

// Date -> "오후 9:42"
function formatKoreanTime(date) {
    const hours = date.getHours();
    const minutes = String(date.getMinutes()).padStart(2, '0');
    return (hours < 12 ? '오전 ' : '오후 ') + (hours % 12 || 12) + ':' + minutes;
}

// "23:00" 또는 "23:00:00" -> 오늘 날짜의 그 시각 Date
function todayAt(time) {
    const [hours, minutes] = time.split(':').map(Number);
    const date = new Date();
    date.setHours(hours, minutes, 0, 0);
    return date;
}
