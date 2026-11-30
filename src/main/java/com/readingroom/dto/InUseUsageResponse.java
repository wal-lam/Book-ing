package com.readingroom.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

// 관리자 실시간 현황의 "이용 중인 좌석" 한 줄
@Getter
@Setter
public class InUseUsageResponse {
    private Long id;
    private String seatNo;
    private String memberName;
    private String loginId;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private int extendCount;
}
