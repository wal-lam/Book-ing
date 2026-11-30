package com.readingroom.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.readingroom.dto.AssignRequest;
import com.readingroom.dto.AssignResponse;
import com.readingroom.dto.CurrentUsageResponse;
import com.readingroom.dto.LoginMember;
import com.readingroom.dto.UsageHistoryResponse;
import com.readingroom.service.UsageService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/usages")
@RequiredArgsConstructor
public class UsageController {

    private final UsageService usageService;

    @PostMapping
    public ResponseEntity<AssignResponse> assign(@Valid @RequestBody AssignRequest request,
                                                 @AuthenticationPrincipal LoginMember loginMember) {
        AssignResponse response = usageService.assign(loginMember.getId(), request.getSeatId(), request.getHours());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 이용 중인 좌석이 없으면 204 No Content
    @GetMapping("/current")
    public ResponseEntity<CurrentUsageResponse> getCurrent(@AuthenticationPrincipal LoginMember loginMember) {
        CurrentUsageResponse current = usageService.getCurrent(loginMember.getId());
        if (current == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(current);
    }

    // 이력이 없으면 빈 배열 []
    @GetMapping("/history")
    public List<UsageHistoryResponse> getHistory(@AuthenticationPrincipal LoginMember loginMember) {
        return usageService.getHistory(loginMember.getId());
    }

    @PostMapping("/{id}/extend")
    public CurrentUsageResponse extend(@PathVariable Long id,
                                       @AuthenticationPrincipal LoginMember loginMember) {
        return usageService.extend(loginMember.getId(), id);
    }

    @PostMapping("/{id}/return")
    public ResponseEntity<Void> returnSeat(@PathVariable Long id,
                                           @AuthenticationPrincipal LoginMember loginMember) {
        usageService.returnSeat(loginMember.getId(), id);
        return ResponseEntity.ok().build();
    }
}
