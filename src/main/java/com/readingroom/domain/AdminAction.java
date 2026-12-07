package com.readingroom.domain;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminAction {
    private Long id;
    private Long adminId;
    private String actionType;   // FORCE_RETURN / SUSPEND / UNSUSPEND
    private Long memberId;
    private Long usageId;        // 강제 반납일 때만
    private Integer suspendDays; // 이용 정지일 때만
    private String reason;
    private LocalDateTime createdAt;
}
