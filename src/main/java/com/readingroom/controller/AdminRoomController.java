package com.readingroom.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.readingroom.dto.RoomRequest;
import com.readingroom.service.RoomService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 관리자 열람실 등록·수정. 목록은 사용자용 GET /api/rooms를 같이 쓴다
@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
public class AdminRoomController {

    private final RoomService roomService;

    @PostMapping
    public ResponseEntity<Long> createRoom(@Valid @RequestBody RoomRequest request) {
        Long roomId = roomService.createRoom(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(roomId);
    }

    @PutMapping("/{roomId}")
    public ResponseEntity<Void> updateRoom(@PathVariable Long roomId,
                                           @Valid @RequestBody RoomRequest request) {
        roomService.updateRoom(roomId, request);
        return ResponseEntity.ok().build();
    }
}
