package com.gym.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class AuditLog {
    private Long id;
    private Long actorUserId;
    private String action;
    private String resourceType;
    private String resourceId;
    private String detail;
    private String ip;
    private String traceId;
    private LocalDateTime createdAt;
}
