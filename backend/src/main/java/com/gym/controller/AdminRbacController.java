package com.gym.controller;

import com.gym.common.ApiResponse;
import com.gym.domain.SysPermission;
import com.gym.dto.CourseDtos.CoachOption;
import com.gym.dto.RbacDtos.CreateUserRequest;
import com.gym.dto.RbacDtos.UpdateRolePermissionsRequest;
import com.gym.dto.RbacDtos.UpdateUserRolesRequest;
import com.gym.dto.RbacDtos.UpdateUserStatusRequest;
import com.gym.dto.RoleView;
import com.gym.dto.UserView;
import com.gym.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminRbacController {

    private final UserService userService;

    public AdminRbacController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users")
    public ApiResponse<List<UserView>> users() {
        return ApiResponse.ok(userService.listUsers());
    }

    @PostMapping("/users")
    public ApiResponse<UserView> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok(userService.createUser(request));
    }

    @PutMapping("/users/{id}/roles")
    public ApiResponse<UserView> updateRoles(@PathVariable Long id,
                                             @Valid @RequestBody UpdateUserRolesRequest request) {
        return ApiResponse.ok(userService.updateUserRoles(id, request));
    }

    @PutMapping("/users/{id}/status")
    public ApiResponse<UserView> updateStatus(@PathVariable Long id,
                                              @Valid @RequestBody UpdateUserStatusRequest request) {
        return ApiResponse.ok(userService.updateUserStatus(id, request));
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleView>> roles() {
        return ApiResponse.ok(userService.listRoles());
    }

    @GetMapping("/permissions")
    public ApiResponse<List<SysPermission>> permissions() {
        return ApiResponse.ok(userService.listPermissions());
    }

    @PutMapping("/roles/{id}/permissions")
    public ApiResponse<RoleView> updateRolePermissions(@PathVariable Long id,
                                                       @Valid @RequestBody UpdateRolePermissionsRequest request) {
        return ApiResponse.ok(userService.updateRolePermissions(id, request));
    }

    @GetMapping("/coaches")
    public ApiResponse<List<CoachOption>> coaches() {
        return ApiResponse.ok(userService.coachOptions());
    }
}
