package com.readingroom.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.readingroom.dto.ForceReturnRequest;
import com.readingroom.dto.LoginMember;
import com.readingroom.dto.RoomStatusResponse;
import com.readingroom.service.RoomService;
import com.readingroom.service.UsageService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 관리자 실시간 현황 화면에서 쓰는 API. /api/admin/** 는 SecurityConfig에서 ADMIN만 허용
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminStatusController {

    private final RoomService roomService;
    private final UsageService usageService;

    @GetMapping("/rooms/{roomId}/status")
    public RoomStatusResponse getRoomStatus(@PathVariable Long roomId) {
        return roomService.getRoomStatus(roomId);
    }

    @PostMapping("/usages/{id}/force-return")
    public ResponseEntity<Void> forceReturn(@AuthenticationPrincipal LoginMember admin,
                                            @PathVariable Long id,
                                            @Valid @RequestBody ForceReturnRequest request) {
        usageService.forceReturn(admin.getId(), id, request.getReason());
        return ResponseEntity.ok().build();
    }
}
