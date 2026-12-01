package com.readingroom.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.readingroom.dto.MemberResponse;
import com.readingroom.dto.SuspendRequest;
import com.readingroom.service.MemberService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 관리자 회원 관리
@RestController
@RequestMapping("/api/admin/members")
@RequiredArgsConstructor
public class AdminMemberController {

    private final MemberService memberService;

    @GetMapping
    public List<MemberResponse> getMembers() {
        return memberService.getMembers();
    }

    @PutMapping("/{memberId}/suspend")
    public ResponseEntity<Void> suspend(@PathVariable Long memberId,
                                        @Valid @RequestBody SuspendRequest request) {
        memberService.suspend(memberId, request.getDays());
        return ResponseEntity.ok().build();
    }
}
