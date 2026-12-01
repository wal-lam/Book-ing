package com.readingroom.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

// 관리자 회원 목록 한 줄. 비밀번호는 담지 않는다
@Getter
@Setter
public class MemberResponse {
    private Long id;
    private String loginId;
    private String name;
    private String email;
    private String role;
    private LocalDateTime suspendedUntil;
    private LocalDateTime createdAt;

    // 지금 정지 중인지 (서비스에서 현재 시각과 비교해 채운다)
    private boolean suspended;
}
