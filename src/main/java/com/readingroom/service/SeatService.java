package com.readingroom.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.readingroom.domain.ReadingRoom;
import com.readingroom.domain.Seat;
import com.readingroom.dto.SeatRequest;
import com.readingroom.exception.BusinessException;
import com.readingroom.mapper.RoomMapper;
import com.readingroom.mapper.SeatMapper;

import lombok.RequiredArgsConstructor;

// 관리자 좌석 관리 (추가, 수정, 사용 중지)
@Service
@RequiredArgsConstructor
public class SeatService {

    private final RoomMapper roomMapper;
    private final SeatMapper seatMapper;

    public List<Seat> getSeats(Long roomId) {
        findRoom(roomId);
        return seatMapper.findAllByRoomId(roomId);
    }

    public Long createSeat(SeatRequest request) {
        findRoom(request.getRoomId());

        Seat seat = new Seat();
        seat.setRoomId(request.getRoomId());
        seat.setSeatNo(request.getSeatNo().trim());
        seat.setPosX(request.getPosX());
        seat.setPosY(request.getPosY());
        seat.setActive(true);
        checkDuplicate(seat);

        seatMapper.insert(seat);
        return seat.getId();
    }

    // 좌석 번호와 위치만 바꾼다. 열람실은 바꾸지 않는다
    public void updateSeat(Long seatId, SeatRequest request) {
        Seat seat = findSeat(seatId);
        seat.setSeatNo(request.getSeatNo().trim());
        seat.setPosX(request.getPosX());
        seat.setPosY(request.getPosY());
        checkDuplicate(seat);

        seatMapper.update(seat);
    }

    // 이용 중인 좌석도 사용 중지할 수 있다. 지금 이용자는 남은 시간까지 쓰고, 새 배정과 연장만 막힌다
    public void changeActive(Long seatId, boolean active) {
        Seat seat = findSeat(seatId);
        seat.setActive(active);
        seatMapper.updateActive(seat);
    }

    private ReadingRoom findRoom(Long roomId) {
        ReadingRoom room = roomId == null ? null : roomMapper.findById(roomId);
        if (room == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "존재하지 않는 열람실입니다.");
        }
        return room;
    }

    private Seat findSeat(Long seatId) {
        Seat seat = seatMapper.findById(seatId);
        if (seat == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "SEAT_NOT_FOUND", "존재하지 않는 좌석입니다.");
        }
        return seat;
    }

    // 같은 열람실 안에서 좌석 번호, 위치가 겹치면 안 된다
    private void checkDuplicate(Seat seat) {
        if (seatMapper.countSameSeatNo(seat) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "SEAT_NO_DUPLICATE", "같은 열람실에 이미 있는 좌석 번호입니다.");
        }
        if (seatMapper.countSamePosition(seat) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "SEAT_POSITION_DUPLICATE", "같은 위치에 이미 좌석이 있습니다.");
        }
    }
}
