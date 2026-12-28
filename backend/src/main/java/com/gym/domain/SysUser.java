package com.gym.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class SysUser {
    private Long id;
    private String username;
    private String passwordHash;
    private String displayName;
    private String phone;
    private Integer status;
    private Integer tokenVersion;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
