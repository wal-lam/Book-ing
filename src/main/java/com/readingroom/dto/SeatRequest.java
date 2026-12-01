package com.readingroom.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// 좌석 추가·수정 요청. roomId는 추가할 때만 쓰고, 수정할 때는 열람실을 바꾸지 않는다
@Getter
@Setter
public class SeatRequest {

    private Long roomId;

    @NotBlank(message = "좌석 번호를 입력하세요.")
    @Size(max = 10, message = "좌석 번호는 10자 이하로 입력하세요.")
    private String seatNo;

    @NotNull(message = "열(X)을 입력하세요.")
    @Min(value = 1, message = "열(X)은 1 이상이어야 합니다.")
    @Max(value = 30, message = "열(X)은 30 이하여야 합니다.")
    private Integer posX;

    @NotNull(message = "행(Y)을 입력하세요.")
    @Min(value = 1, message = "행(Y)은 1 이상이어야 합니다.")
    @Max(value = 30, message = "행(Y)은 30 이하여야 합니다.")
    private Integer posY;
}
