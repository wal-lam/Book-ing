package com.readingroom.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.readingroom.domain.SeatUsage;

@Mapper
public interface UsageMapper {

    int countInUseByMemberId(Long memberId);

    int countInUseBySeatId(Long seatId);

    void insert(SeatUsage usage);
}
