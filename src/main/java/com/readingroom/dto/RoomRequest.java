package com.readingroom.dto;

import java.time.LocalTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// 열람실 등록·수정 요청. 시각은 "09:00" 형식
@Getter
@Setter
public class RoomRequest {

    @NotBlank(message = "이름을 입력하세요.")
    @Size(max = 50, message = "이름은 50자 이하로 입력하세요.")
    private String name;

    @NotBlank(message = "위치를 입력하세요.")
    @Size(max = 100, message = "위치는 100자 이하로 입력하세요.")
    private String location;

    @NotNull(message = "운영 시작 시각을 입력하세요.")
    private LocalTime openTime;

    @NotNull(message = "운영 종료 시각을 입력하세요.")
    private LocalTime closeTime;

    // boolean으로 두면 값이 빠졌을 때 false(운영 중지)가 되므로 Boolean + @NotNull
    @NotNull(message = "운영 여부를 선택하세요.")
    private Boolean active;
}
