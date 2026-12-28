package com.gym.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class RbacDtos {

    private RbacDtos() {
    }

    public record CreateUserRequest(
            @NotBlank(message = "用户名不能为空")
            @Size(min = 3, max = 50, message = "用户名长度应为 3-50 位")
            String username,
            @NotBlank(message = "初始密码不能为空")
            @Size(min = 8, max = 72, message = "密码长度应为 8-72 位")
            String password,
            @NotBlank(message = "显示名称不能为空")
            String displayName,
            String phone,
            @NotEmpty(message = "至少选择一个角色")
            List<String> roleCodes
    ) {
    }

    public record UpdateUserRolesRequest(
            @NotEmpty(message = "至少选择一个角色")
            List<String> roleCodes
    ) {
    }

    public record UpdateUserStatusRequest(
            @NotNull(message = "状态不能为空")
            @Min(value = 0, message = "状态只能是 0 或 1")
            @Max(value = 1, message = "状态只能是 0 或 1")
            Integer status
    ) {
    }

    public record UpdateRolePermissionsRequest(
            @NotNull(message = "权限列表不能为空")
            List<Long> permissionIds
    ) {
    }
}
