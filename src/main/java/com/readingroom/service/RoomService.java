package com.readingroom.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.readingroom.dto.RoomResponse;
import com.readingroom.mapper.RoomMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomMapper roomMapper;

    public List<RoomResponse> getRooms() {
        return roomMapper.findAllWithSeatCount();
    }
}
