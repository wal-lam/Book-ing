package com.readingroom.domain;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SeatUsage {
    private Long id;
    private Long seatId;
    private Long memberId;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private LocalDateTime returnedAt;
    private int extendCount;
    private String status;
}
