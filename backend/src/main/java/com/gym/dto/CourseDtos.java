package com.gym.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class CourseDtos {

    private CourseDtos() {
    }

    public record CourseRequest(
            @NotBlank(message = "课程名称不能为空")
            @Size(max = 100, message = "课程名称不能超过 100 字")
            String name,
            @Size(max = 50, message = "课程分类不能超过 50 字")
            String category,
            @Size(max = 500, message = "课程介绍不能超过 500 字")
            String description,
            @Size(max = 20, message = "难度不能超过 20 字")
            String difficulty,
            @NotNull(message = "课程时长不能为空")
            @Min(value = 10, message = "课程时长至少 10 分钟")
            Integer durationMinutes,
            @NotNull(message = "默认容量不能为空")
            @Min(value = 1, message = "默认容量必须大于 0")
            Integer defaultCapacity,
            String status
    ) {
    }

    public record CoachOption(
            Long id,
            Long userId,
            String username,
            String name,
            String specialty
    ) {
    }
}
