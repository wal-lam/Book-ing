package com.readingroom.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// @Scheduled가 붙은 메서드를 주기적으로 실행하도록 켠다
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
