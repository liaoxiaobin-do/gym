package com.gym;

import com.gym.dto.BookingDtos.BookingResult;
import com.gym.dto.BookingDtos.CancelResult;
import com.gym.dto.BookingView;
import com.gym.mapper.CourseBookingMapper;
import com.gym.mapper.CourseScheduleMapper;
import com.gym.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class BookingConcurrencyTest {

    private static final Long SCHEDULE_ID = 1L;
    private static final Long COACH_USER_ID = 1L;
    private static final Long MEMBER_ID_START = 1000L;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private CourseScheduleMapper scheduleMapper;

    @Autowired
    private CourseBookingMapper bookingMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void resetDatabase() {
        SecurityContextHolder.clearContext();
        jdbc.update("DELETE FROM audit_log");
        jdbc.update("DELETE FROM course_booking");
        jdbc.update("DELETE FROM course_schedule");
        jdbc.update("DELETE FROM course");
        jdbc.update("DELETE FROM member_profile");
        jdbc.update("DELETE FROM coach_profile");
        jdbc.update("DELETE FROM sys_user");
    }

    @Test
    void onlyCapacityMembersConfirmedAndAllOthersEnterWaitlist() throws Exception {
        int memberCount = 120;
        int capacity = 5;
        seedSchedule(capacity, memberCount);

        List<Long> memberIds = memberList(memberCount);
        ExecutorService pool = Executors.newFixedThreadPool(memberCount);
        CountDownLatch ready = new CountDownLatch(memberCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<BookingResult>> futures = new ArrayList<>();
        try {
            for (Long memberId : memberIds) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    return withAuth(memberId, "booking:create:self", () -> bookingService.book(memberId, SCHEDULE_ID));
                }));
            }
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<BookingResult> results = new ArrayList<>();
            for (Future<BookingResult> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }

            long confirmed = results.stream().filter(result -> "CONFIRMED".equals(result.status())).count();
            long waitlisted = results.stream().filter(result -> "WAITLISTED".equals(result.status())).count();
            assertThat(confirmed).isEqualTo(capacity);
            assertThat(waitlisted).isEqualTo(memberCount - capacity);

            var schedule = scheduleMapper.findById(SCHEDULE_ID);
            assertThat(schedule.getBookedCount()).isEqualTo(capacity);
            assertThat(bookingMapper.countConfirmedBySchedule(SCHEDULE_ID)).isEqualTo(capacity);
            assertThat(bookingMapper.countWaitlistedBySchedule(SCHEDULE_ID)).isEqualTo(memberCount - capacity);
            assertThat((int) bookingMapper.countWaitlistedBySchedule(SCHEDULE_ID))
                    .isEqualTo(schedule.getWaitlistSeq());

            List<Integer> queueNos = results.stream()
                    .filter(result -> "WAITLISTED".equals(result.status()))
                    .map(BookingResult::queueNo)
                    .toList();
            Set<Integer> uniqueQueueNos = new HashSet<>(queueNos);
            assertThat(uniqueQueueNos).hasSize(memberCount - capacity);
            assertThat(queueNos).contains(1, memberCount - capacity);
        } finally {
            pool.shutdownNow();
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void cancelConfirmedPromotesOldestWaiterWithoutChangingBookedCount() {
        seedSchedule(2, 3);
        List<Long> members = memberList(3);

        BookingResult first = withAuth(members.get(0), "booking:create:self",
                () -> bookingService.book(members.get(0), SCHEDULE_ID));
        BookingResult second = withAuth(members.get(1), "booking:create:self",
                () -> bookingService.book(members.get(1), SCHEDULE_ID));
        BookingResult third = withAuth(members.get(2), "booking:create:self",
                () -> bookingService.book(members.get(2), SCHEDULE_ID));
        assertThat(List.of(first.status(), second.status(), third.status()))
                .containsExactly("CONFIRMED", "CONFIRMED", "WAITLISTED");
        assertThat(third.queueNo()).isEqualTo(1);

        CancelResult cancel = withAuth(members.get(0), "booking:cancel:self",
                () -> bookingService.cancel(members.get(0), SCHEDULE_ID));
        assertThat(cancel.promotedNext()).isTrue();

        var schedule = scheduleMapper.findById(SCHEDULE_ID);
        assertThat(schedule.getBookedCount()).isEqualTo(2);
        assertThat(bookingMapper.countConfirmedBySchedule(SCHEDULE_ID)).isEqualTo(2);
        assertThat(bookingMapper.countWaitlistedBySchedule(SCHEDULE_ID)).isZero();
        assertThat(bookingMapper.findByScheduleAndMember(SCHEDULE_ID, members.get(0)).getStatus())
                .isEqualTo("CANCELLED");
        assertThat(bookingMapper.findByScheduleAndMember(SCHEDULE_ID, members.get(2)).getStatus())
                .isEqualTo("CONFIRMED");

        List<BookingView> views = withAuth(members.get(2), "booking:read:self",
                () -> bookingService.myBookings(members.get(2)));
        assertThat(views).hasSize(1);
        assertThat(views.get(0).getStatus()).isEqualTo("CONFIRMED");
    }

    @Test
    void repeatedConcurrentRequestsFromSameMemberCreateSingleRecord() throws Exception {
        seedSchedule(5, 1);
        Long memberId = MEMBER_ID_START;
        int attempts = 20;
        ExecutorService pool = Executors.newFixedThreadPool(12);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<BookingResult>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < attempts; i++) {
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return withAuth(memberId, "booking:create:self",
                            () -> bookingService.book(memberId, SCHEDULE_ID));
                }));
            }
            start.countDown();
            Set<Long> bookingIds = new HashSet<>();
            for (Future<BookingResult> future : futures) {
                BookingResult result = future.get(20, TimeUnit.SECONDS);
                assertThat(result.status()).isEqualTo("CONFIRMED");
                bookingIds.add(result.bookingId());
            }
            assertThat(bookingIds).hasSize(1);
            assertThat(scheduleMapper.findById(SCHEDULE_ID).getBookedCount()).isEqualTo(1);
            assertThat(bookingMapper.countConfirmedBySchedule(SCHEDULE_ID)).isEqualTo(1);
        } finally {
            pool.shutdownNow();
            SecurityContextHolder.clearContext();
        }
    }

    private void seedSchedule(int capacity, int memberCount) {
        jdbc.update("INSERT INTO sys_user (id, username, password_hash, display_name, status, token_version) VALUES (?, ?, ?, ?, 1, 0)",
                COACH_USER_ID, "coach-test", "hash", "测试教练");
        jdbc.update("INSERT INTO coach_profile (id, user_id, specialty) VALUES (1, ?, '力量训练')", COACH_USER_ID);

        for (int i = 0; i < memberCount; i++) {
            long userId = MEMBER_ID_START + i;
            jdbc.update("INSERT INTO sys_user (id, username, password_hash, display_name, status, token_version) VALUES (?, ?, ?, ?, 1, 0)",
                    userId, "member" + i, "hash", "会员" + i);
            jdbc.update("INSERT INTO member_profile (user_id, membership_level) VALUES (?, 1)", userId);
        }
        jdbc.update("INSERT INTO course (id, name, category, duration_minutes, default_capacity, status) VALUES (1, '测试搏击课', '有氧', 50, ?, 'ACTIVE')",
                capacity);
        LocalDateTime startsAt = LocalDateTime.now().plusDays(2);
        jdbc.update("""
                        INSERT INTO course_schedule
                            (id, course_id, coach_id, room, starts_at, ends_at, booking_deadline, cancel_deadline,
                             capacity, booked_count, waitlist_seq, status, version)
                        VALUES (1, 1, 1, 'A 教室', ?, ?, ?, ?, ?, 0, 0, 'OPEN', 0)
                        """,
                startsAt,
                startsAt.plusHours(1),
                startsAt.minusHours(1),
                startsAt.minusHours(2),
                capacity);
    }

    private List<Long> memberList(int count) {
        return java.util.stream.LongStream.range(0, count)
                .mapToObj(i -> MEMBER_ID_START + i)
                .collect(Collectors.toList());
    }

    private <T> T withAuth(Long userId, String authority, Supplier<T> action) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(String.valueOf(userId))
                .claim("username", "member" + userId)
                .claim("roles", List.of("MEMBER"))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(
                jwt,
                List.of(new SimpleGrantedAuthority(authority)),
                "member" + userId
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        try {
            return action.get();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
