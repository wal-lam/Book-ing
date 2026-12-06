package com.readingroom.dto;

import java.time.LocalDateTime;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Getter;
import lombok.Setter;

// 남은 시간을 화면에서 1초마다 계산하므로 시작/종료는 날짜까지 보낸다 (예: 2026-11-30T13:30:00)
@Getter
@Setter
public class CurrentUsageResponse {
    private Long id;
    // 배치도 링크(seats.html?roomId=)에 쓴다
    private Long roomId;
    private String roomName;
    private String roomLocation;
    private String seatNo;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private int extendCount;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime closeTime;
}
