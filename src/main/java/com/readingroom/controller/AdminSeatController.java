package com.readingroom.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.readingroom.domain.Seat;
import com.readingroom.dto.SeatActiveRequest;
import com.readingroom.dto.SeatRequest;
import com.readingroom.service.SeatService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 관리자 좌석 관리
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminSeatController {

    private final SeatService seatService;

    @GetMapping("/rooms/{roomId}/seats")
    public List<Seat> getSeats(@PathVariable Long roomId) {
        return seatService.getSeats(roomId);
    }

    @PostMapping("/seats")
    public ResponseEntity<Long> createSeat(@Valid @RequestBody SeatRequest request) {
        Long seatId = seatService.createSeat(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(seatId);
    }

    @PutMapping("/seats/{seatId}")
    public ResponseEntity<Void> updateSeat(@PathVariable Long seatId,
                                           @Valid @RequestBody SeatRequest request) {
        seatService.updateSeat(seatId, request);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/seats/{seatId}/active")
    public ResponseEntity<Void> changeActive(@PathVariable Long seatId,
                                             @Valid @RequestBody SeatActiveRequest request) {
        seatService.changeActive(seatId, request.getActive());
        return ResponseEntity.ok().build();
    }
}
