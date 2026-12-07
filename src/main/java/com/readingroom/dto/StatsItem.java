package com.readingroom.dto;

import lombok.Getter;
import lombok.Setter;

// 막대 하나. 시간대별("09시")과 열람실별("제1열람실")에 같이 쓴다
@Getter
@Setter
public class StatsItem {
    private String label;
    private long usedMinutes;      // 실제로 좌석이 사용된 분 (좌석 2개가 1시간씩이면 120분)
    private long capacityMinutes;  // 쓸 수 있었던 최대 분 (좌석 수 x 운영 분 x 일수)
    private double rate;           // 이용률(%) = usedMinutes / capacityMinutes x 100, 소수 첫째 자리
    private int count;             // 그 시간대(열람실)에 시작한 이용 건수
}
