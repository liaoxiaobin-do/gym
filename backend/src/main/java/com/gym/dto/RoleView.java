package com.gym.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class RoleView {
    private Long id;
    private String code;
    private String name;
    private String description;
    private List<Long> permissionIds = new ArrayList<>();
    private List<String> permissionCodes = new ArrayList<>();
}
