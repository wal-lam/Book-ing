package com.readingroom.dto;

import java.time.LocalDate;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StatsResponse {
    private LocalDate from;
    private LocalDate to;
    private int days;
    private List<StatsItem> hours;
    private List<StatsItem> rooms;
}
