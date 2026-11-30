package com.readingroom.domain;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Seat {
    private Long id;
    private Long roomId;
    private String seatNo;
    private int posX;
    private int posY;
    private boolean active;
}
