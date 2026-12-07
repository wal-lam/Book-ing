package com.readingroom.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

// 통계 계산에 필요한 이용 기록 한 건 (화면에 그대로 내보내지 않는다)
@Getter
@Setter
public class StatsUsageRow {
    private Long roomId;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private LocalDateTime returnedAt;
}
