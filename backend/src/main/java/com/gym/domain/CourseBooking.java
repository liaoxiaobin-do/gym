package com.gym.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class CourseBooking {
    private Long id;
    private Long scheduleId;
    private Long memberId;
    private String status;
    private Integer queueNo;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime cancelledAt;
}
