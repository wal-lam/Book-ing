package com.readingroom.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

// 관리자 조치 기록 한 줄. 화면에 바로 쓰도록 이름, 좌석 번호를 JOIN해서 담는다
@Getter
@Setter
public class AdminActionResponse {
    private Long id;
    private String actionType;
    private Integer suspendDays;
    private String reason;
    private LocalDateTime createdAt;
    private String adminName;
    private String memberName;
    private String memberLoginId;
    // 강제 반납일 때만 값이 있다
    private String roomName;
    private String seatNo;
}
