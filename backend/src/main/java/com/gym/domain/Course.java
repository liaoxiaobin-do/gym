package com.gym.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class Course {
    private Long id;
    private String name;
    private String category;
    private String description;
    private String difficulty;
    private Integer durationMinutes;
    private Integer defaultCapacity;
    private String status;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
