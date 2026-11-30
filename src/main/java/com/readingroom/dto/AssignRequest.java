package com.readingroom.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssignRequest {

    @NotNull(message = "좌석을 선택하세요.")
    private Long seatId;

    // 2시간 또는 4시간인지는 서비스에서 확인한다
    @NotNull(message = "이용 시간을 선택하세요.")
    private Integer hours;
}
