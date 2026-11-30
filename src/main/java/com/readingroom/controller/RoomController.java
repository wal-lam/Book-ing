package com.readingroom.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.readingroom.dto.LoginMember;
import com.readingroom.dto.RoomResponse;
import com.readingroom.dto.SeatMapResponse;
import com.readingroom.service.RoomService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    public List<RoomResponse> getRooms() {
        return roomService.getRooms();
    }

    @GetMapping("/{roomId}/seats")
    public SeatMapResponse getSeatMap(@PathVariable Long roomId,
                                      @AuthenticationPrincipal LoginMember loginMember) {
        return roomService.getSeatMap(roomId, loginMember.getId());
    }
}
