package com.readingroom.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.readingroom.domain.SeatUsage;
import com.readingroom.dto.CurrentUsageResponse;

@Mapper
public interface UsageMapper {

    int countInUseByMemberId(Long memberId);

    int countInUseBySeatId(Long seatId);

    void insert(SeatUsage usage);

    CurrentUsageResponse findCurrentByMemberId(Long memberId);

    SeatUsage findByIdForUpdate(Long id);

    void updateEndAt(SeatUsage usage);

    void updateToReturned(SeatUsage usage);
}
