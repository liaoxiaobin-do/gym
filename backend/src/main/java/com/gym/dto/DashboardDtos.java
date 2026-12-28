package com.gym.dto;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record AdminDashboard(
            long memberCount,
            long courseCount,
            long scheduleCount,
            long confirmedBookingCount,
            long waitlistCount
    ) {
    }

    public record MemberDashboard(
            long confirmedCount,
            long waitlistCount,
            long availableScheduleCount,
            long totalScheduleCount
    ) {
    }
}
