package com.gym.controller;

import com.gym.common.ApiResponse;
import com.gym.dto.BookingDtos.BookingResult;
import com.gym.dto.BookingDtos.CancelResult;
import com.gym.dto.BookingView;
import com.gym.dto.ScheduleView;
import com.gym.security.SecurityUtils;
import com.gym.service.BookingService;
import com.gym.service.ScheduleService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final ScheduleService scheduleService;
    private final BookingService bookingService;

    public BookingController(ScheduleService scheduleService, BookingService bookingService) {
        this.scheduleService = scheduleService;
        this.bookingService = bookingService;
    }

    @GetMapping("/schedules")
    public ApiResponse<List<ScheduleView>> schedules(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long courseId
    ) {
        return ApiResponse.ok(scheduleService.memberList(SecurityUtils.currentUserId(), from, to, keyword, courseId));
    }

    @GetMapping("/schedules/{id}")
    public ApiResponse<ScheduleView> scheduleDetail(@PathVariable Long id) {
        return ApiResponse.ok(scheduleService.detail(SecurityUtils.currentUserId(), id));
    }

    @PostMapping("/schedules/{id}/book")
    public ApiResponse<BookingResult> book(@PathVariable Long id) {
        return ApiResponse.ok(bookingService.book(SecurityUtils.currentUserId(), id));
    }

    @PostMapping("/schedules/{id}/cancel")
    public ApiResponse<CancelResult> cancel(@PathVariable Long id) {
        return ApiResponse.ok(bookingService.cancel(SecurityUtils.currentUserId(), id));
    }

    @GetMapping("/my/bookings")
    public ApiResponse<List<BookingView>> myBookings() {
        return ApiResponse.ok(bookingService.myBookings(SecurityUtils.currentUserId()));
    }
}
