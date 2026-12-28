package com.gym.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class MemberProfile {
    private Long id;
    private Long userId;
    private String gender;
    private LocalDate birthday;
    private Integer heightCm;
    private BigDecimal weightKg;
    private Integer membershipLevel;
    private LocalDate membershipExpireAt;
    private String emergencyContact;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
