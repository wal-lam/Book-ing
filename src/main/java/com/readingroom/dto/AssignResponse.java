package com.readingroom.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AssignResponse {
    private Long usageId;
    private String seatNo;

    @JsonFormat(pattern = "HH:mm")
    private LocalDateTime endAt;
}
