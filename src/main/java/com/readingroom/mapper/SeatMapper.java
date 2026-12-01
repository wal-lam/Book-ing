package com.readingroom.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.readingroom.domain.Seat;
import com.readingroom.dto.SeatResponse;

@Mapper
public interface SeatMapper {

    List<SeatResponse> findByRoomId(Long roomId);

    List<Seat> findAllByRoomId(Long roomId);

    int countSameSeatNo(Seat seat);

    int countSamePosition(Seat seat);

    void insert(Seat seat);

    void update(Seat seat);

    void updateActive(Seat seat);

    Seat findById(Long id);

    Seat findByIdForUpdate(Long id);
}
