package com.readingroom.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.readingroom.domain.ReadingRoom;
import com.readingroom.dto.RoomResponse;

@Mapper
public interface RoomMapper {

    List<RoomResponse> findAllWithSeatCount();

    ReadingRoom findById(Long id);

    ReadingRoom findBySeatId(Long seatId);

    void insert(ReadingRoom room);

    void update(ReadingRoom room);
}
