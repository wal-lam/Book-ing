package com.readingroom.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.readingroom.dto.RoomResponse;
import com.readingroom.dto.StatsItem;
import com.readingroom.dto.StatsResponse;
import com.readingroom.dto.StatsUsageRow;
import com.readingroom.exception.BusinessException;
import com.readingroom.mapper.RoomMapper;
import com.readingroom.mapper.UsageMapper;

import lombok.RequiredArgsConstructor;

// 관리자 이용 통계. 이용 기록을 가져와 Java에서 시간대별, 열람실별로 나눠 더한다
@Service
@RequiredArgsConstructor
public class StatsService {

    private static final int MAX_DAYS = 90;

    private final RoomMapper roomMapper;
    private final UsageMapper usageMapper;

    public StatsResponse getStats(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PERIOD", "시작일이 종료일보다 늦습니다.");
        }
        int days = (int) ChronoUnit.DAYS.between(from, to) + 1;
        if (days > MAX_DAYS) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PERIOD", "기간은 최대 " + MAX_DAYS + "일까지 조회할 수 있습니다.");
        }

        // 종료일 하루 전체를 넣으려고 끝은 종료일 다음 날 0시 (이 시각은 포함하지 않음)
        LocalDateTime periodStart = from.atStartOfDay();
        LocalDateTime periodEnd = to.plusDays(1).atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        List<RoomResponse> rooms = roomMapper.findAllWithSeatCount();
        List<StatsUsageRow> usages = usageMapper.findForStats(periodStart, periodEnd);

        // 시간대(0~23시)별, 열람실별 사용 초와 시작 건수
        long[] hourUsedSeconds = new long[24];
        int[] hourCount = new int[24];
        Map<Long, Long> roomUsedSeconds = new HashMap<>();
        Map<Long, Integer> roomCount = new HashMap<>();

        for (StatsUsageRow usage : usages) {
            // 실제로 자리를 쓴 구간: 반납했으면 반납 시각까지, 아직 이용 중이면 지금까지
            LocalDateTime end = usage.getReturnedAt() != null ? usage.getReturnedAt() : earlier(usage.getEndAt(), now);
            // 조회 기간 밖으로 나간 부분은 자른다
            LocalDateTime start = later(usage.getStartAt(), periodStart);
            end = earlier(end, periodEnd);

            // 정각 단위로 잘라 각 시간대에 더한다. 13:30~15:30이면 13시 30분, 14시 60분, 15시 30분
            LocalDateTime time = start;
            while (time.isBefore(end)) {
                LocalDateTime next = earlier(time.truncatedTo(ChronoUnit.HOURS).plusHours(1), end);
                long seconds = Duration.between(time, next).getSeconds();
                hourUsedSeconds[time.getHour()] += seconds;
                roomUsedSeconds.merge(usage.getRoomId(), seconds, Long::sum);
                time = next;
            }

            // 건수는 기간 안에서 시작한 이용만 센다
            if (!usage.getStartAt().isBefore(periodStart)) {
                hourCount[usage.getStartAt().getHour()]++;
                roomCount.merge(usage.getRoomId(), 1, Integer::sum);
            }
        }

        // 시간대별: 그 시간에 문을 연 열람실들의 (좌석 수 x 열려 있는 분)을 더해 최대치를 구한다
        List<StatsItem> hourItems = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            long capacityMinutes = 0;
            for (RoomResponse room : rooms) {
                capacityMinutes += (long) room.getTotalSeats() * openMinutesInHour(room, hour) * days;
            }
            // 어느 열람실도 열지 않는 시간대는 보여 주지 않는다
            if (capacityMinutes == 0) {
                continue;
            }
            hourItems.add(createItem(String.format("%02d시", hour), hourUsedSeconds[hour] / 60, capacityMinutes, hourCount[hour]));
        }

        // 열람실별: 좌석 수 x 하루 운영 분 x 일수
        List<StatsItem> roomItems = new ArrayList<>();
        for (RoomResponse room : rooms) {
            long openMinutes = minutesOf(room.getCloseTime()) - minutesOf(room.getOpenTime());
            long capacityMinutes = (long) room.getTotalSeats() * openMinutes * days;
            long usedMinutes = roomUsedSeconds.getOrDefault(room.getId(), 0L) / 60;
            roomItems.add(createItem(room.getName(), usedMinutes, capacityMinutes, roomCount.getOrDefault(room.getId(), 0)));
        }

        StatsResponse response = new StatsResponse();
        response.setFrom(from);
        response.setTo(to);
        response.setDays(days);
        response.setHours(hourItems);
        response.setRooms(roomItems);
        return response;
    }

    private StatsItem createItem(String label, long usedMinutes, long capacityMinutes, int count) {
        StatsItem item = new StatsItem();
        item.setLabel(label);
        item.setUsedMinutes(usedMinutes);
        item.setCapacityMinutes(capacityMinutes);
        // 소수 첫째 자리까지 (12.34 -> 12.3)
        item.setRate(capacityMinutes == 0 ? 0 : Math.round(usedMinutes * 1000.0 / capacityMinutes) / 10.0);
        item.setCount(count);
        return item;
    }

    // hour시 정각부터 1시간 중 열람실이 열려 있는 분. 09:00~22:00 열람실이면 8시는 0, 9시는 60
    private int openMinutesInHour(RoomResponse room, int hour) {
        int from = Math.max(minutesOf(room.getOpenTime()), hour * 60);
        int to = Math.min(minutesOf(room.getCloseTime()), hour * 60 + 60);
        return Math.max(0, to - from);
    }

    // 09:30 -> 570 (0시부터 지난 분)
    private int minutesOf(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    private LocalDateTime earlier(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }

    private LocalDateTime later(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }
}
