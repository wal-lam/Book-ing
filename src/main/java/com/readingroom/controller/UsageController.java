package com.readingroom.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.readingroom.dto.AssignRequest;
import com.readingroom.dto.AssignResponse;
import com.readingroom.dto.LoginMember;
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
}
