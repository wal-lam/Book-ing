package com.readingroom.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

// 이용 이력 한 줄. 이용 중이면 returnedAt은 null
@Getter
@Setter
public class UsageHistoryResponse {
    private Long id;
    private String roomName;
    private String seatNo;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private LocalDateTime returnedAt;
    private int extendCount;
    private String status;
}
