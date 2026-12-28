package com.gym.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class BookingView {
    private Long id;
    private Long scheduleId;
    private Long memberId;
    private String memberUsername;
    private String memberName;
    private Long courseId;
    private String courseName;
    private String category;
    private String coachName;
    private String room;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private LocalDateTime cancelDeadline;
    private String status;
    private Integer queueNo;
    private LocalDateTime createdAt;
    private LocalDateTime cancelledAt;
    private Boolean cancellable;
}
