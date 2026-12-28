package com.gym.dto;

import com.gym.domain.SysRole;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class UserView {
    private Long id;
    private String username;
    private String displayName;
    private String phone;
    private Integer status;
    private LocalDateTime createdAt;
    private List<String> roles = new ArrayList<>();
    private List<SysRole> roleDetails = new ArrayList<>();
}
