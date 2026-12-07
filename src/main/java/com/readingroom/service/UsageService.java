package com.readingroom.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.readingroom.domain.AdminAction;
import com.readingroom.domain.Member;
import com.readingroom.domain.ReadingRoom;
import com.readingroom.domain.Seat;
import com.readingroom.domain.SeatUsage;
import com.readingroom.dto.AssignResponse;
import com.readingroom.dto.CurrentUsageResponse;
import com.readingroom.dto.UsageHistoryResponse;
import com.readingroom.exception.BusinessException;
import com.readingroom.mapper.AdminActionMapper;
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
    private final AdminActionMapper adminActionMapper;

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

    // 이용 중인 좌석이 없으면 null
    public CurrentUsageResponse getCurrent(Long memberId) {
        return usageMapper.findCurrentByMemberId(memberId);
    }

    @Transactional
    public CurrentUsageResponse extend(Long memberId, Long usageId) {
        SeatUsage usage = findMyUsageInUse(memberId, usageId);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        LocalDateTime endAt = usage.getEndAt();

        if (!now.isBefore(endAt)) {
            throw new BusinessException(HttpStatus.CONFLICT, "USAGE_EXPIRED", "이용 시간이 끝나 연장할 수 없습니다.");
        }

        // 이용 중에 관리자가 이용 정지/사용 중지했으면, 남은 시간까지만 쓰고 연장은 막는다
        Member member = memberMapper.findById(memberId);
        if (member.getSuspendedUntil() != null && member.getSuspendedUntil().isAfter(now)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "MEMBER_SUSPENDED", "이용 정지 중이라 연장할 수 없습니다.");
        }
        ReadingRoom room = roomMapper.findBySeatId(usage.getSeatId());
        if (!room.isActive()) {
            throw new BusinessException(HttpStatus.CONFLICT, "ROOM_INACTIVE", "운영 중지된 열람실이라 연장할 수 없습니다.");
        }
        Seat seat = seatMapper.findById(usage.getSeatId());
        if (!seat.isActive()) {
            throw new BusinessException(HttpStatus.CONFLICT, "SEAT_INACTIVE", "사용 중지된 좌석이라 연장할 수 없습니다.");
        }

        if (now.isBefore(endAt.minusMinutes(30))) {
            throw new BusinessException(HttpStatus.CONFLICT, "EXTEND_NOT_YET", "연장은 종료 30분 전부터 가능합니다.");
        }
        if (usage.getExtendCount() >= 2) {
            throw new BusinessException(HttpStatus.CONFLICT, "EXTEND_LIMIT", "연장은 최대 2회까지 가능합니다.");
        }

        // 연장 후에도 운영 종료 시각을 넘을 수 없다
        LocalDateTime closeAt = usage.getStartAt().toLocalDate().atTime(room.getCloseTime());
        if (!endAt.isBefore(closeAt)) {
            throw new BusinessException(HttpStatus.CONFLICT, "EXTEND_CLOSE_TIME", "운영 종료 시각까지 이용 중이라 연장할 수 없습니다.");
        }

        LocalDateTime newEndAt = endAt.plusHours(2);
        if (newEndAt.isAfter(closeAt)) {
            newEndAt = closeAt;
        }

        usage.setEndAt(newEndAt);
        usage.setExtendCount(usage.getExtendCount() + 1);
        usageMapper.updateEndAt(usage);

        return usageMapper.findCurrentByMemberId(memberId);
    }

    @Transactional
    public void returnSeat(Long memberId, Long usageId) {
        SeatUsage usage = findMyUsageInUse(memberId, usageId);

        usage.setStatus("RETURNED");
        usage.setReturnedAt(LocalDateTime.now().withNano(0));
        usageMapper.updateToReturned(usage);
    }

    // 관리자 강제 반납. 회원 본인 확인 없이 이용 중인지만 본다.
    // 반납 처리와 조치 기록 저장을 한 트랜잭션으로 묶어, 둘 중 하나만 반영되는 일이 없게 한다
    @Transactional
    public void forceReturn(Long adminId, Long usageId, String reason) {
        SeatUsage usage = usageMapper.findByIdForUpdate(usageId);
        if (usage == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "USAGE_NOT_FOUND", "이용 기록을 찾을 수 없습니다.");
        }
        if (!"IN_USE".equals(usage.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "USAGE_ENDED", "이미 종료된 이용입니다.");
        }

        LocalDateTime now = LocalDateTime.now().withNano(0);
        usage.setStatus("FORCE_RETURNED");
        usage.setReturnedAt(now);
        usageMapper.updateToReturned(usage);

        AdminAction action = new AdminAction();
        action.setAdminId(adminId);
        action.setActionType("FORCE_RETURN");
        action.setMemberId(usage.getMemberId());
        action.setUsageId(usage.getId());
        action.setReason(reason.trim());
        action.setCreatedAt(now);
        adminActionMapper.insert(action);
    }

    public List<UsageHistoryResponse> getHistory(Long memberId) {
        return usageMapper.findHistoryByMemberId(memberId);
    }

    // 스케줄러가 호출. 처리한 건수를 돌려준다
    public int autoReturnExpired() {
        return usageMapper.updateExpiredToAutoReturned(LocalDateTime.now().withNano(0));
    }

    // 이용 기록을 잠그고, 내 기록이면서 이용 중인지 확인한다
    private SeatUsage findMyUsageInUse(Long memberId, Long usageId) {
        SeatUsage usage = usageMapper.findByIdForUpdate(usageId);

        // 남의 기록이면 있다는 사실도 알리지 않도록 '없음'과 같은 응답을 준다
        if (usage == null || !usage.getMemberId().equals(memberId)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "USAGE_NOT_FOUND", "이용 기록을 찾을 수 없습니다.");
        }
        if (!"IN_USE".equals(usage.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "USAGE_ENDED", "이미 종료된 이용입니다.");
        }
        return usage;
    }
}
