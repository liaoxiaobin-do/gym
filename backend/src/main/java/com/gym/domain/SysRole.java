package com.gym.domain;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SysRole {
    private Long id;
    private String code;
    private String name;
    private String description;
}
