package com.readingroom.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.readingroom.exception.BusinessException;

// 좌석 배정 동시성 테스트.
// 개발 DB(booking)를 그대로 쓰므로, 테스트 전용 열람실(동시성테스트실)과 회원(ctest01~10)만 만들고 끝나면 지운다.
// 스레드마다 따로 커밋해야 동시 요청이 되므로 @Transactional 롤백은 쓰지 않는다.
@SpringBootTest
class UsageServiceConcurrencyTest {

    private static final String TEST_ROOM = "동시성테스트실";
    private static final int THREAD_COUNT = 10;

    @Autowired
    private UsageService usageService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private List<Long> memberIds;
    private List<Long> seatIds;

    @BeforeEach
    void setUp() {
        // 앞선 실행이 중간에 멈춰 데이터가 남았을 수도 있으니 먼저 지운다
        cleanUp();

        // 시간에 상관없이 배정되도록 00:00~23:59 운영
        jdbcTemplate.update("INSERT INTO reading_room (name, location, open_time, close_time) VALUES (?, '테스트', '00:00', '23:59')", TEST_ROOM);
        Long roomId = jdbcTemplate.queryForObject("SELECT id FROM reading_room WHERE name = ?", Long.class, TEST_ROOM);
        for (int i = 1; i <= 5; i++) {
            jdbcTemplate.update("INSERT INTO seat (room_id, seat_no, pos_x, pos_y) VALUES (?, ?, ?, 1)", roomId, "T-" + i, i);
        }
        seatIds = jdbcTemplate.queryForList("SELECT id FROM seat WHERE room_id = ? ORDER BY id", Long.class, roomId);

        for (int i = 1; i <= THREAD_COUNT; i++) {
            jdbcTemplate.update("INSERT INTO member (login_id, password, name, email) VALUES (?, 'test-no-login', ?, 'ctest@example.com')",
                    String.format("ctest%02d", i), "테스트" + i);
        }
        memberIds = jdbcTemplate.queryForList("SELECT id FROM member WHERE login_id LIKE 'ctest%' ORDER BY id", Long.class);
    }

    @AfterEach
    void tearDown() {
        cleanUp();
    }

    // 외래키 때문에 이용 기록 -> 좌석 -> 열람실 -> 회원 순서로 지운다
    private void cleanUp() {
        jdbcTemplate.update("DELETE FROM seat_usage WHERE member_id IN (SELECT id FROM member WHERE login_id LIKE 'ctest%')"
                + " OR seat_id IN (SELECT s.id FROM seat s JOIN reading_room r ON r.id = s.room_id WHERE r.name = ?)", TEST_ROOM);
        jdbcTemplate.update("DELETE FROM seat WHERE room_id IN (SELECT id FROM reading_room WHERE name = ?)", TEST_ROOM);
        jdbcTemplate.update("DELETE FROM reading_room WHERE name = ?", TEST_ROOM);
        jdbcTemplate.update("DELETE FROM member WHERE login_id LIKE 'ctest%'");
    }

    @RepeatedTest(5)
    @DisplayName("회원 10명이 같은 좌석에 동시에 배정 요청하면 1명만 성공한다")
    void sameSeatManyMembers() throws InterruptedException {
        Long seatId = seatIds.get(0);
        AtomicInteger successCount = new AtomicInteger();
        List<String> failCodes = Collections.synchronizedList(new ArrayList<>());

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch startLatch = new CountDownLatch(1);           // 출발 신호
        CountDownLatch doneLatch = new CountDownLatch(THREAD_COUNT); // 모두 끝났는지

        for (Long memberId : memberIds) {
            executor.submit(() -> {
                try {
                    startLatch.await(); // 10개 스레드가 여기서 기다렸다가 동시에 출발
                    usageService.assign(memberId, seatId, 2);
                    successCount.incrementAndGet();
                } catch (BusinessException e) {
                    failCodes.add(e.getCode());
                } catch (Exception e) {
                    failCodes.add(e.getClass().getSimpleName());
                } finally {
                    doneLatch.countDown();
                }
            });
        }
        startLatch.countDown();
        doneLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        Integer inUse = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM seat_usage WHERE seat_id = ? AND status = 'IN_USE'", Integer.class, seatId);
        System.out.println("[같은 좌석] 성공 " + successCount.get() + ", 실패 " + failCodes + ", DB 이용 중 " + inUse);

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failCodes).hasSize(THREAD_COUNT - 1).containsOnly("SEAT_ALREADY_IN_USE");
        assertThat(inUse).isEqualTo(1);
    }

    @RepeatedTest(5)
    @DisplayName("한 회원이 서로 다른 좌석 5개에 동시에 배정 요청하면 1건만 성공한다")
    void oneMemberManySeats() throws InterruptedException {
        Long memberId = memberIds.get(0);
        AtomicInteger successCount = new AtomicInteger();
        List<String> failCodes = Collections.synchronizedList(new ArrayList<>());

        ExecutorService executor = Executors.newFixedThreadPool(seatIds.size());
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(seatIds.size());

        for (Long seatId : seatIds) {
            executor.submit(() -> {
                try {
                    startLatch.await();
                    usageService.assign(memberId, seatId, 2);
                    successCount.incrementAndGet();
                } catch (BusinessException e) {
                    failCodes.add(e.getCode());
                } catch (Exception e) {
                    failCodes.add(e.getClass().getSimpleName());
                } finally {
                    doneLatch.countDown();
                }
            });
        }
        startLatch.countDown();
        doneLatch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        Integer inUse = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM seat_usage WHERE member_id = ? AND status = 'IN_USE'", Integer.class, memberId);
        System.out.println("[한 회원] 성공 " + successCount.get() + ", 실패 " + failCodes + ", DB 이용 중 " + inUse);

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failCodes).hasSize(seatIds.size() - 1).containsOnly("ALREADY_USING");
        assertThat(inUse).isEqualTo(1);
    }
}
