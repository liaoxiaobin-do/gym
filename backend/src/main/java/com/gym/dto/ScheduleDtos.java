package com.gym.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ScheduleDtos {

    private ScheduleDtos() {
    }

    public record ScheduleRequest(
            @NotNull(message = "课程不能为空") Long courseId,
            @NotNull(message = "教练不能为空") Long coachId,
            @NotBlank(message = "上课场地不能为空")
            @Size(max = 100, message = "场地不能超过 100 字")
            String room,
            @NotNull(message = "开始时间不能为空") LocalDateTime startsAt,
            @NotNull(message = "结束时间不能为空") LocalDateTime endsAt,
            @NotNull(message = "报名截止时间不能为空") LocalDateTime bookingDeadline,
            @NotNull(message = "取消截止时间不能为空") LocalDateTime cancelDeadline,
            @NotNull(message = "课程容量不能为空")
            @Min(value = 1, message = "课程容量必须大于 0")
            Integer capacity,
            String status
    ) {
    }
}
