package com.gym.service;

import com.gym.common.BusinessException;
import com.gym.config.AppProperties;
import com.gym.domain.SysUser;
import com.gym.dto.AuthDtos.AuthResult;
import com.gym.dto.AuthDtos.LoginRequest;
import com.gym.dto.AuthDtos.UserInfo;
import com.gym.mapper.UserMapper;
import com.gym.security.JwtService;
import com.gym.security.RefreshSession;
import com.gym.security.RefreshTokenStore;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenStore refreshTokenStore;
    private final AppProperties properties;
    private final AuditService auditService;

    public AuthService(UserMapper userMapper,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       RefreshTokenStore refreshTokenStore,
                       AppProperties properties,
                       AuditService auditService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenStore = refreshTokenStore;
        this.properties = properties;
        this.auditService = auditService;
    }

    public AuthResult login(LoginRequest request) {
        SysUser user = userMapper.findByUsername(request.username().trim());
        if (user == null
                || !Integer.valueOf(1).equals(user.getStatus())
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        UserInfo userInfo = buildUserInfo(user);
        if (userInfo.roles().isEmpty()) {
            throw BusinessException.forbidden("账号尚未分配角色");
        }
        String accessToken = jwtService.issueAccessToken(userInfo, user.getTokenVersion());
        String refreshToken = newRefreshToken();
        Duration refreshTtl = properties.getSecurity().getJwt().getRefreshTokenTtl();
        refreshTokenStore.save(
                hashToken(refreshToken),
                new RefreshSession(user.getId(), user.getUsername(),
                        Instant.now().plus(refreshTtl).toEpochMilli()),
                refreshTtl
        );
        auditService.log(user.getId(), "AUTH_LOGIN", "USER", user.getId(), "登录成功");
        return new AuthResult(accessToken, jwtService.accessTokenTtlSeconds(), refreshToken, userInfo);
    }

    public AuthResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw BusinessException.unauthorized("登录已过期，请重新登录");
        }
        String newRefreshToken = newRefreshToken();
        Duration refreshTtl = properties.getSecurity().getJwt().getRefreshTokenTtl();
        RefreshSession session = refreshTokenStore.rotate(
                hashToken(rawRefreshToken),
                hashToken(newRefreshToken),
                refreshTtl
        );
        if (session == null) {
            throw BusinessException.unauthorized("登录已过期，请重新登录");
        }
        SysUser user = userMapper.findById(session.userId());
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            refreshTokenStore.delete(hashToken(newRefreshToken));
            throw BusinessException.unauthorized("账号不可用，请重新登录");
        }
        UserInfo userInfo = buildUserInfo(user);
        String accessToken = jwtService.issueAccessToken(userInfo, user.getTokenVersion());
        return new AuthResult(accessToken, jwtService.accessTokenTtlSeconds(), newRefreshToken, userInfo);
    }

    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenStore.delete(hashToken(rawRefreshToken));
        }
    }

    public UserInfo currentUser(Long userId) {
        SysUser user = userMapper.findById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw BusinessException.unauthorized("账号不可用，请重新登录");
        }
        return buildUserInfo(user);
    }

    public UserInfo buildUserInfo(SysUser user) {
        List<String> roles = userMapper.findRoleCodesByUserId(user.getId());
        List<String> permissions = userMapper.findPermissionCodesByUserId(user.getId());
        return new UserInfo(user.getId(), user.getUsername(), user.getDisplayName(), user.getPhone(), roles, permissions);
    }

    private String newRefreshToken() {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
