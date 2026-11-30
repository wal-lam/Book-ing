package com.readingroom.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

// 관리자 실시간 현황: 배치도 + 이용 중인 좌석 목록
@Getter
@AllArgsConstructor
public class RoomStatusResponse {
    private SeatMapResponse room;
    private List<InUseUsageResponse> usages;
}
