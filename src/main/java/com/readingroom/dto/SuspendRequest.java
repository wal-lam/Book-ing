package com.readingroom.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

// 이용 정지 일수. 1, 3, 7, 30일 중 하나. 0이면 정지 해제
@Getter
@Setter
public class SuspendRequest {

    @NotNull(message = "정지 기간을 선택하세요.")
    private Integer days;
}
