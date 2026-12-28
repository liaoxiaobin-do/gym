package com.gym.controller;

import com.gym.common.ApiResponse;
import com.gym.dto.BookingView;
import com.gym.dto.ScheduleView;
import com.gym.security.SecurityUtils;
import com.gym.service.ScheduleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/coach")
public class CoachController {

    private final ScheduleService scheduleService;

    public CoachController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @GetMapping("/schedules")
    public ApiResponse<List<ScheduleView>> schedules() {
        return ApiResponse.ok(scheduleService.coachSchedules(SecurityUtils.currentUserId()));
    }

    @GetMapping("/schedules/{id}/bookings")
    public ApiResponse<List<BookingView>> roster(@PathVariable Long id) {
        return ApiResponse.ok(scheduleService.coachRoster(id, SecurityUtils.currentUserId()));
    }
}
