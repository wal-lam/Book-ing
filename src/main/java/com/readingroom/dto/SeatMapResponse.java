package com.readingroom.dto;

import java.time.LocalTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.readingroom.domain.ReadingRoom;

import lombok.Getter;

@Getter
public class SeatMapResponse {
    private Long roomId;
    private String name;
    private String location;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime openTime;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime closeTime;

    private boolean active;
    private List<SeatResponse> seats;

    public SeatMapResponse(ReadingRoom room, List<SeatResponse> seats) {
        this.roomId = room.getId();
        this.name = room.getName();
        this.location = room.getLocation();
        this.openTime = room.getOpenTime();
        this.closeTime = room.getCloseTime();
        this.active = room.isActive();
        this.seats = seats;
    }
}
