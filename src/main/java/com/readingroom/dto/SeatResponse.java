package com.readingroom.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SeatResponse {
    private Long id;
    private String seatNo;
    private int posX;
    private int posY;

    // AVAILABLE / IN_USE / MINE / INACTIVE (서비스에서 계산)
    private String status;

    // 상태 계산에만 쓰고 화면으로는 보내지 않는다
    @JsonIgnore
    private boolean active;

    @JsonIgnore
    private Long usageMemberId;
}
