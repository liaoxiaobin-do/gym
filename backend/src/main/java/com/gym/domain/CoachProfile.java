package com.gym.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class CoachProfile {
    private Long id;
    private Long userId;
    private String specialty;
    private String bio;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
