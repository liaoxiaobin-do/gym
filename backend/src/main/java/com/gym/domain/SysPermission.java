package com.gym.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SysPermission {
    private Long id;
    private String code;
    private String name;
    private String type;
    private String description;
}
