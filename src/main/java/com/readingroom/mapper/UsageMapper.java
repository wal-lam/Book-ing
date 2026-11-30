package com.readingroom.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.readingroom.domain.SeatUsage;
import com.readingroom.dto.CurrentUsageResponse;
import com.readingroom.dto.InUseUsageResponse;
import com.readingroom.dto.UsageHistoryResponse;

@Mapper
public interface UsageMapper {

    int countInUseByMemberId(Long memberId);

    int countInUseBySeatId(Long seatId);

    void insert(SeatUsage usage);

    CurrentUsageResponse findCurrentByMemberId(Long memberId);

    SeatUsage findByIdForUpdate(Long id);

    void updateEndAt(SeatUsage usage);

    void updateToReturned(SeatUsage usage);

    int updateExpiredToAutoReturned(LocalDateTime now);

    List<UsageHistoryResponse> findHistoryByMemberId(Long memberId);

    List<InUseUsageResponse> findInUseByRoomId(Long roomId);
}
