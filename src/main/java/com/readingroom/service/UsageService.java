package com.readingroom.service;

import java.time.LocalDateTime;
import java.time.LocalTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.readingroom.domain.Member;
import com.readingroom.domain.ReadingRoom;
import com.readingroom.domain.Seat;
import com.readingroom.domain.SeatUsage;
import com.readingroom.dto.AssignResponse;
import com.readingroom.exception.BusinessException;
import com.readingroom.mapper.MemberMapper;
import com.readingroom.mapper.RoomMapper;
import com.readingroom.mapper.SeatMapper;
import com.readingroom.mapper.UsageMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsageService {

    private final MemberMapper memberMapper;
    private final SeatMapper seatMapper;
    private final RoomMapper roomMapper;
    private final UsageMapper usageMapper;

    @Transactional
    public AssignResponse assign(Long memberId, Long seatId, int hours) {
        if (hours != 2 && hours != 4) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_HOURS", "이용 시간은 2시간 또는 4시간만 선택할 수 있습니다.");
        }

        LocalDateTime now = LocalDateTime.now().withNano(0);

        // 1. 회원 행 잠금 -> 2. 좌석 행 잠금. 순서를 항상 같게 지켜 데드락을 피한다
        Member member = memberMapper.findByIdForUpdate(memberId);
        if (member.getSuspendedUntil() != null && member.getSuspendedUntil().isAfter(now)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "MEMBER_SUSPENDED", "이용 정지된 회원은 좌석을 배정받을 수 없습니다.");
        }

        Seat seat = seatMapper.findByIdForUpdate(seatId);
        if (seat == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "SEAT_NOT_FOUND", "존재하지 않는 좌석입니다.");
        }
        if (!seat.isActive()) {
            throw new BusinessException(HttpStatus.CONFLICT, "SEAT_INACTIVE", "사용 중지된 좌석입니다.");
        }

        // 잠금을 모두 잡은 뒤에 나머지를 조회한다 (앞서 끝난 다른 배정 결과를 볼 수 있도록)
        ReadingRoom room = roomMapper.findById(seat.getRoomId());
        if (!room.isActive()) {
            throw new BusinessException(HttpStatus.CONFLICT, "ROOM_INACTIVE", "운영 중지된 열람실입니다.");
        }
        LocalTime nowTime = now.toLocalTime();
        if (nowTime.isBefore(room.getOpenTime()) || !nowTime.isBefore(room.getCloseTime())) {
            throw new BusinessException(HttpStatus.CONFLICT, "ROOM_CLOSED", "열람실 운영 시간이 아닙니다.");
        }

        if (usageMapper.countInUseByMemberId(memberId) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_USING", "이미 이용 중인 좌석이 있습니다.");
        }
        if (usageMapper.countInUseBySeatId(seatId) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "SEAT_ALREADY_IN_USE", "이미 사용 중인 좌석입니다.");
        }

        // 종료 시각은 운영 종료 시각을 넘을 수 없다
        LocalDateTime endAt = now.plusHours(hours);
        LocalDateTime closeAt = now.toLocalDate().atTime(room.getCloseTime());
        if (endAt.isAfter(closeAt)) {
            endAt = closeAt;
        }

        SeatUsage usage = new SeatUsage();
        usage.setSeatId(seatId);
        usage.setMemberId(memberId);
        usage.setStartAt(now);
        usage.setEndAt(endAt);
        usage.setStatus("IN_USE");
        usageMapper.insert(usage);

        return new AssignResponse(usage.getId(), seat.getSeatNo(), endAt);
    }
}
