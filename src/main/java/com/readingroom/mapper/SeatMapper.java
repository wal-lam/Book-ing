package com.readingroom.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.readingroom.domain.Seat;
import com.readingroom.dto.SeatResponse;

@Mapper
public interface SeatMapper {

    List<SeatResponse> findByRoomId(Long roomId);

    Seat findById(Long id);

    Seat findByIdForUpdate(Long id);
}
