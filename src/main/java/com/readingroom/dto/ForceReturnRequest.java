package com.readingroom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ForceReturnRequest {

    @NotBlank(message = "강제 반납 사유를 입력하세요.")
    @Size(max = 200, message = "사유는 200자 이내로 입력하세요.")
    private String reason;
}
