package com.readingroom.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.readingroom.domain.ReadingRoom;
import com.readingroom.dto.InUseUsageResponse;
import com.readingroom.dto.RoomRequest;
import com.readingroom.dto.RoomResponse;
import com.readingroom.dto.RoomStatusResponse;
import com.readingroom.dto.SeatMapResponse;
import com.readingroom.dto.SeatResponse;
import com.readingroom.exception.BusinessException;
import com.readingroom.mapper.RoomMapper;
import com.readingroom.mapper.SeatMapper;
import com.readingroom.mapper.UsageMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomMapper roomMapper;
    private final SeatMapper seatMapper;
    private final UsageMapper usageMapper;

    public List<RoomResponse> getRooms() {
        return roomMapper.findAllWithSeatCount();
    }

    public SeatMapResponse getSeatMap(Long roomId, Long memberId) {
        ReadingRoom room = roomMapper.findById(roomId);
        if (room == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "존재하지 않는 열람실입니다.");
        }

        List<SeatResponse> seats = seatMapper.findByRoomId(roomId);
        for (SeatResponse seat : seats) {
            seat.setStatus(getSeatStatus(room, seat, memberId));
        }

        return new SeatMapResponse(room, seats);
    }

    // 관리자 실시간 현황. 회원 id를 null로 넘겨 '내 자리' 없이 사용 중으로만 표시한다
    public RoomStatusResponse getRoomStatus(Long roomId) {
        SeatMapResponse room = getSeatMap(roomId, null);
        List<InUseUsageResponse> usages = usageMapper.findInUseByRoomId(roomId);
        return new RoomStatusResponse(room, usages);
    }

    public Long createRoom(RoomRequest request) {
        ReadingRoom room = new ReadingRoom();
        copyRequest(request, room);
        roomMapper.insert(room);
        return room.getId();
    }

    public void updateRoom(Long roomId, RoomRequest request) {
        ReadingRoom room = roomMapper.findById(roomId);
        if (room == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "존재하지 않는 열람실입니다.");
        }
        copyRequest(request, room);
        roomMapper.update(room);
    }

    // 등록과 수정이 같은 검사와 값 복사를 한다
    private void copyRequest(RoomRequest request, ReadingRoom room) {
        if (!request.getOpenTime().isBefore(request.getCloseTime())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ROOM_TIME", "운영 종료 시각은 시작 시각보다 늦어야 합니다.");
        }
        room.setName(request.getName());
        room.setLocation(request.getLocation());
        room.setOpenTime(request.getOpenTime());
        room.setCloseTime(request.getCloseTime());
        room.setActive(request.getActive());
    }

    // 사용 중지 > 빈 자리 > 내 자리 > 사용 중 순서로 판단
    private String getSeatStatus(ReadingRoom room, SeatResponse seat, Long memberId) {
        if (!room.isActive() || !seat.isActive()) {
            return "INACTIVE";
        }
        if (seat.getUsageMemberId() == null) {
            return "AVAILABLE";
        }
        if (seat.getUsageMemberId().equals(memberId)) {
            return "MINE";
        }
        return "IN_USE";
    }
}
