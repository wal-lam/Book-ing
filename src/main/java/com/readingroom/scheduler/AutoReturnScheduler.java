package com.readingroom.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.readingroom.service.UsageService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class AutoReturnScheduler {

    private final UsageService usageService;

    // 1분마다 종료 시각이 지난 이용을 자동 반납한다
    @Scheduled(fixedRate = 60000)
    public void autoReturn() {
        int count = usageService.autoReturnExpired();
        if (count > 0) {
            log.info("자동 반납 {}건", count);
        }
    }
}
