package com.readingroom.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.readingroom.domain.SeatUsage;
import com.readingroom.dto.CurrentUsageResponse;
import com.readingroom.dto.InUseUsageResponse;
import com.readingroom.dto.StatsUsageRow;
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

    // 값이 두 개라 XML에서 쓸 이름을 @Param으로 붙인다
    List<StatsUsageRow> findForStats(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
