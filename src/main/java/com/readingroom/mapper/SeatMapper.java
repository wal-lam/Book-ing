package com.readingroom.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.readingroom.dto.SeatResponse;

@Mapper
public interface SeatMapper {

    List<SeatResponse> findByRoomId(Long roomId);
}
