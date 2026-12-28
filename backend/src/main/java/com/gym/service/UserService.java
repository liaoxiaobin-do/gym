package com.gym.service;

import com.gym.common.BusinessException;
import com.gym.domain.CoachProfile;
import com.gym.domain.MemberProfile;
import com.gym.domain.SysPermission;
import com.gym.domain.SysRole;
import com.gym.domain.SysUser;
import com.gym.dto.CourseDtos.CoachOption;
import com.gym.dto.RbacDtos.CreateUserRequest;
import com.gym.dto.RbacDtos.UpdateRolePermissionsRequest;
import com.gym.dto.RbacDtos.UpdateUserRolesRequest;
import com.gym.dto.RbacDtos.UpdateUserStatusRequest;
import com.gym.dto.RoleView;
import com.gym.dto.UserView;
import com.gym.mapper.CoachProfileMapper;
import com.gym.mapper.MemberProfileMapper;
import com.gym.mapper.PermissionMapper;
import com.gym.mapper.RoleMapper;
import com.gym.mapper.UserMapper;
import com.gym.security.SecurityUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    private final PasswordEncoder passwordEncoder;
    private final MemberProfileMapper memberProfileMapper;
    private final CoachProfileMapper coachProfileMapper;
    private final AuditService auditService;

    public UserService(UserMapper userMapper,
                       RoleMapper roleMapper,
                       PermissionMapper permissionMapper,
                       PasswordEncoder passwordEncoder,
                       MemberProfileMapper memberProfileMapper,
                       CoachProfileMapper coachProfileMapper,
                       AuditService auditService) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.passwordEncoder = passwordEncoder;
        this.memberProfileMapper = memberProfileMapper;
        this.coachProfileMapper = coachProfileMapper;
        this.auditService = auditService;
    }

    @PreAuthorize("hasAuthority('rbac:view')")
    public List<UserView> listUsers() {
        return userMapper.findAll().stream().map(this::toUserView).toList();
    }

    @PreAuthorize("hasAuthority('rbac:manage')")
    @Transactional
    public UserView createUser(CreateUserRequest request) {
        String username = request.username().trim();
        if (userMapper.countByUsername(username) > 0) {
            throw BusinessException.conflict("用户名已存在");
        }
        List<SysRole> roles = resolveRoles(request.roleCodes());

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName().trim());
        user.setPhone(trimToNull(request.phone()));
        user.setStatus(1);
        userMapper.insert(user);

        attachRoles(user.getId(), roles);
        createProfilesIfNeeded(user.getId(), roles);
        auditService.log("USER_CREATE", "USER", user.getId(), "创建用户 " + username);
        return toUserView(userMapper.findById(user.getId()));
    }

    @PreAuthorize("hasAuthority('rbac:manage')")
    @Transactional
    public UserView updateUserRoles(Long userId, UpdateUserRolesRequest request) {
        SysUser user = requireUser(userId);
        List<SysRole> newRoles = resolveRoles(request.roleCodes());
        Set<String> newRoleCodes = newRoles.stream().map(SysRole::getCode).collect(Collectors.toSet());
        List<String> oldRoleCodes = userMapper.findRoleCodesByUserId(userId);

        if (oldRoleCodes.contains("ADMIN") && !newRoleCodes.contains("ADMIN")) {
            if (userId.equals(SecurityUtils.currentUserId())) {
                throw BusinessException.conflict("不能移除自己的管理员角色");
            }
            if (userMapper.countUsersByRoleCode("ADMIN") <= 1) {
                throw BusinessException.conflict("系统至少保留一个管理员");
            }
        }

        userMapper.deleteUserRoles(userId);
        attachRoles(userId, newRoles);
        createProfilesIfNeeded(userId, newRoles);
        userMapper.bumpTokenVersion(userId);
        auditService.log("USER_ROLE_UPDATE", "USER", userId, "角色变更：" + oldRoleCodes + " -> " + newRoleCodes);
        return toUserView(user);
    }

    @PreAuthorize("hasAuthority('rbac:manage')")
    @Transactional
    public UserView updateUserStatus(Long userId, UpdateUserStatusRequest request) {
        SysUser user = requireUser(userId);
        if (userId.equals(SecurityUtils.currentUserId()) && request.status() == 0) {
            throw BusinessException.conflict("不能停用当前登录账号");
        }
        userMapper.updateStatus(userId, request.status());
        userMapper.bumpTokenVersion(userId);
        auditService.log("USER_STATUS_UPDATE", "USER", userId,
                request.status() == 1 ? "启用账号" : "停用账号");
        user.setStatus(request.status());
        return toUserView(user);
    }

    @PreAuthorize("hasAuthority('rbac:view')")
    public List<RoleView> listRoles() {
        List<SysPermission> permissions = permissionMapper.findAll();
        Map<Long, String> permissionCodeById = permissions.stream()
                .collect(Collectors.toMap(SysPermission::getId, SysPermission::getCode));
        return roleMapper.findAll().stream().map(role -> {
            RoleView view = new RoleView();
            view.setId(role.getId());
            view.setCode(role.getCode());
            view.setName(role.getName());
            view.setDescription(role.getDescription());
            List<Long> permissionIds = roleMapper.findPermissionIdsByRoleId(role.getId());
            view.setPermissionIds(permissionIds);
            view.setPermissionCodes(permissionIds.stream()
                    .map(permissionCodeById::get)
                    .filter(java.util.Objects::nonNull)
                    .toList());
            return view;
        }).toList();
    }

    @PreAuthorize("hasAuthority('rbac:view')")
    public List<SysPermission> listPermissions() {
        return permissionMapper.findAll();
    }

    @PreAuthorize("hasAuthority('rbac:manage')")
    @Transactional
    public RoleView updateRolePermissions(Long roleId, UpdateRolePermissionsRequest request) {
        SysRole role = roleMapper.findById(roleId);
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }
        List<Long> permissionIds = new ArrayList<>(new LinkedHashSet<>(request.permissionIds()));
        if (permissionIds.isEmpty()) {
            throw BusinessException.badRequest("角色至少保留一个权限");
        }
        List<SysPermission> permissions = permissionMapper.findByIds(permissionIds);
        if (permissions.size() != permissionIds.size()) {
            throw BusinessException.badRequest("包含不存在的权限");
        }
        if ("ADMIN".equals(role.getCode())) {
            Set<String> codes = permissions.stream().map(SysPermission::getCode).collect(Collectors.toSet());
            if (!codes.contains("rbac:manage") || !codes.contains("rbac:view")) {
                throw BusinessException.conflict("ADMIN 角色必须保留权限管理和查看权限");
            }
        }
        roleMapper.deleteRolePermissions(roleId);
        roleMapper.insertRolePermissions(roleId, permissionIds);
        userMapper.bumpTokenVersionByRoleId(roleId);
        auditService.log("ROLE_PERMISSION_UPDATE", "ROLE", roleId,
                "更新角色 " + role.getCode() + " 权限：" + permissions.stream().map(SysPermission::getCode).toList());
        return listRoles().stream().filter(item -> item.getId().equals(roleId)).findFirst()
                .orElseThrow(() -> BusinessException.notFound("角色不存在"));
    }

    @PreAuthorize("hasAuthority('schedule:manage')")
    public List<CoachOption> coachOptions() {
        return coachProfileMapper.findCoachOptions();
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userMapper.findById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return user;
    }

    private List<SysRole> resolveRoles(List<String> roleCodes) {
        List<String> codes = roleCodes.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(code -> code.trim().toUpperCase())
                .distinct()
                .toList();
        if (codes.isEmpty()) {
            throw BusinessException.badRequest("至少选择一个角色");
        }
        List<SysRole> roles = roleMapper.findByCodes(codes);
        if (roles.size() != codes.size()) {
            Set<String> found = roles.stream().map(SysRole::getCode).collect(Collectors.toSet());
            List<String> missing = codes.stream().filter(code -> !found.contains(code)).toList();
            throw BusinessException.badRequest("角色不存在：" + String.join(", ", missing));
        }
        return roles;
    }

    private void attachRoles(Long userId, List<SysRole> roles) {
        for (SysRole role : roles) {
            userMapper.insertUserRole(userId, role.getId());
        }
    }

    private void createProfilesIfNeeded(Long userId, List<SysRole> roles) {
        Set<String> codes = roles.stream().map(SysRole::getCode).collect(Collectors.toSet());
        if (codes.contains("MEMBER") && memberProfileMapper.findByUserId(userId) == null) {
            MemberProfile profile = new MemberProfile();
            profile.setUserId(userId);
            profile.setMembershipLevel(1);
            memberProfileMapper.insert(profile);
        }
        if (codes.contains("COACH") && coachProfileMapper.findByUserId(userId) == null) {
            CoachProfile profile = new CoachProfile();
            profile.setUserId(userId);
            profile.setSpecialty("");
            profile.setBio("");
            coachProfileMapper.insert(profile);
        }
    }

    private UserView toUserView(SysUser user) {
        UserView view = new UserView();
        view.setId(user.getId());
        view.setUsername(user.getUsername());
        view.setDisplayName(user.getDisplayName());
        view.setPhone(user.getPhone());
        view.setStatus(user.getStatus());
        view.setCreatedAt(user.getCreatedAt());
        List<SysRole> roles = userMapper.findRolesByUserId(user.getId());
        view.setRoleDetails(roles);
        view.setRoles(roles.stream().map(SysRole::getCode).toList());
        return view;
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
