package com.gym.controller;

import com.gym.common.ApiResponse;
import com.gym.domain.AuditLog;
import com.gym.dto.BookingDtos.ConsistencyReport;
import com.gym.dto.BookingView;
import com.gym.dto.ScheduleDtos.ScheduleRequest;
import com.gym.dto.ScheduleView;
import com.gym.service.AuditService;
import com.gym.service.BookingService;
import com.gym.service.ScheduleService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminScheduleController {

    private final ScheduleService scheduleService;
    private final BookingService bookingService;
    private final AuditService auditService;

    public AdminScheduleController(ScheduleService scheduleService,
                                   BookingService bookingService,
                                   AuditService auditService) {
        this.scheduleService = scheduleService;
        this.bookingService = bookingService;
        this.auditService = auditService;
    }

    @GetMapping("/schedules")
    public ApiResponse<List<ScheduleView>> schedules(
            @RequestParam(required = false) String status,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.ok(scheduleService.adminList(status, from, to, keyword));
    }

    @PostMapping("/schedules")
    public ApiResponse<ScheduleView> create(@Valid @RequestBody ScheduleRequest request) {
        return ApiResponse.ok(scheduleService.create(request));
    }

    @PutMapping("/schedules/{id}")
    public ApiResponse<ScheduleView> update(@PathVariable Long id,
                                            @Valid @RequestBody ScheduleRequest request) {
        return ApiResponse.ok(scheduleService.update(id, request));
    }

    @GetMapping("/schedules/{id}/bookings")
    public ApiResponse<List<BookingView>> roster(@PathVariable Long id,
                                                 @RequestParam(required = false) String status) {
        return ApiResponse.ok(scheduleService.adminRoster(id, status));
    }

    @GetMapping("/booking-consistency")
    public ApiResponse<List<ConsistencyReport>> consistency() {
        return ApiResponse.ok(bookingService.checkConsistency());
    }

    @GetMapping("/audit-logs")
    public ApiResponse<List<AuditLog>> auditLogs(@RequestParam(defaultValue = "200") int limit) {
        return ApiResponse.ok(auditService.recent(limit));
    }
}
