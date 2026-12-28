package com.gym.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class MemberDtos {

    private MemberDtos() {
    }

    public record MemberProfileUpdateRequest(
            @Size(max = 100, message = "紧急联系人不能超过 100 字") String emergencyContact,
            @Size(max = 10, message = "性别不能超过 10 字") String gender,
            LocalDate birthday,
            @Min(value = 50, message = "身高应大于 50cm")
            @Max(value = 250, message = "身高应小于 250cm")
            Integer heightCm,
            @DecimalMin(value = "20.0", message = "体重应大于 20kg")
            @DecimalMax(value = "300.0", message = "体重应小于 300kg")
            BigDecimal weightKg
    ) {
    }

    public record MemberProfileView(
            Long userId,
            String username,
            String displayName,
            String phone,
            String gender,
            LocalDate birthday,
            Integer heightCm,
            BigDecimal weightKg,
            Integer membershipLevel,
            LocalDate membershipExpireAt,
            String emergencyContact
    ) {
    }
}
