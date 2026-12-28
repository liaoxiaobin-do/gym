package com.gym.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class CourseSchedule {
    private Long id;
    private Long courseId;
    private Long coachId;
    private String room;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private LocalDateTime bookingDeadline;
    private LocalDateTime cancelDeadline;
    private Integer capacity;
    private Integer bookedCount;
    private Integer waitlistSeq;
    private String status;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
