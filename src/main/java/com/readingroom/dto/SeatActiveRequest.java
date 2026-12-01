package com.readingroom.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

// 좌석 사용 중지(false) / 사용 재개(true)
@Getter
@Setter
public class SeatActiveRequest {

    @NotNull(message = "사용 여부를 선택하세요.")
    private Boolean active;
}
