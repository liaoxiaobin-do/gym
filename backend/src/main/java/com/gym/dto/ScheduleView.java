package com.gym.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class ScheduleView {
    private Long id;
    private Long courseId;
    private String courseName;
    private String category;
    private String difficulty;
    private Integer durationMinutes;
    private Long coachId;
    private Long coachUserId;
    private String coachName;
    private String room;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private LocalDateTime bookingDeadline;
    private LocalDateTime cancelDeadline;
    private Integer capacity;
    private Integer bookedCount;
    private Integer remainingSeats;
    private Integer waitlistCount;
    private String status;
    private LocalDateTime createdAt;
    private String myBookingStatus;
    private Integer myQueueNo;
    private Boolean cancellable;
}
