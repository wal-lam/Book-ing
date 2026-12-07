package com.readingroom;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BookingApplication {

    public static void main(String[] args) {
        // 서버 PC 시간대와 상관없이 LocalDateTime.now()가 한국 시간이 되도록
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));
        SpringApplication.run(BookingApplication.class, args);
    }
}
