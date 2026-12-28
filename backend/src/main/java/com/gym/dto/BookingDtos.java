package com.gym.dto;

public final class BookingDtos {

    private BookingDtos() {
    }

    public record BookingResult(
            Long bookingId,
            Long scheduleId,
            String status,
            Integer queueNo,
            String message
    ) {
    }

    public record CancelResult(
            Long bookingId,
            Long scheduleId,
            String status,
            boolean promotedNext,
            String message
    ) {
    }

    public record ConsistencyReport(
            Long scheduleId,
            int bookedCount,
            long confirmedRecords,
            boolean consistent
    ) {
    }
}
