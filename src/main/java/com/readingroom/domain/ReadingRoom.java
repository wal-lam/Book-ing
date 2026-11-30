package com.readingroom.domain;

import java.time.LocalTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReadingRoom {
    private Long id;
    private String name;
    private String location;
    private LocalTime openTime;
    private LocalTime closeTime;
    private boolean active;
}
