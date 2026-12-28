package com.gym;

import com.gym.common.BusinessException;
import com.gym.dto.AuthDtos.AuthResult;
import com.gym.dto.AuthDtos.LoginRequest;
import com.gym.dto.AuthDtos.UserInfo;
import com.gym.mapper.MemberProfileMapper;
import com.gym.mapper.UserMapper;
import com.gym.security.JwtService;
import com.gym.service.AuthService;
import com.gym.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class RbacAndAuthTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private MemberProfileMapper memberProfileMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void resetDatabase() {
        SecurityContextHolder.clearContext();
        jdbc.update("DELETE FROM audit_log");
        jdbc.update("DELETE FROM course_booking");
        jdbc.update("DELETE FROM course_schedule");
        jdbc.update("DELETE FROM course");
        jdbc.update("DELETE FROM member_profile");
        jdbc.update("DELETE FROM coach_profile");
        jdbc.update("DELETE FROM sys_user");
    }

    @Test
    void methodSecurityRejectsMissingAuthorityAndAllowsGrantedAuthority() {
        long adminId = insertUser("rbac-admin", "Gym@123456", "权限管理员", 1);
        jdbc.update("INSERT INTO sys_user_role (user_id, role_id) VALUES (?, 1)", adminId);

        assertThatThrownBy(() -> userService.listUsers())
                .isInstanceOf(AuthenticationException.class);

        List<?> users = withAuth(adminId, List.of("rbac:view"), () -> userService.listUsers());
        assertThat(users).hasSize(1);

        assertThatThrownBy(() -> withAuth(adminId, List.of("booking:read:self"), () -> userService.listUsers()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void tokenVersionChangeImmediatelyInvalidatesExistingAccessToken() {
        long userId = insertUser("version-member", "Gym@123456", "版本会员", 1);
        UserInfo info = authService.currentUser(userId);
        String token = jwtService.issueAccessToken(info, 0);

        assertThat(jwtDecoder.decode(token).getSubject()).isEqualTo(String.valueOf(userId));

        userMapper.bumpTokenVersion(userId);
        assertThatThrownBy(() -> jwtDecoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void refreshTokenRotatesAndCannotBeReusedAfterLogout() {
        long userId = insertUser("refresh-member", "Gym@123456", "刷新会员", 1);
        jdbc.update("INSERT INTO sys_user_role (user_id, role_id) VALUES (?, 3)", userId);
        jdbc.update("INSERT INTO member_profile (user_id, membership_level) VALUES (?, 1)", userId);

        AuthResult login = authService.login(new LoginRequest("refresh-member", "Gym@123456"));
        assertThat(login.accessToken()).isNotBlank();
        assertThat(login.user().permissions()).contains("booking:create:self");

        AuthResult refreshed = authService.refresh(login.refreshToken());
        assertThat(refreshed.refreshToken()).isNotEqualTo(login.refreshToken());
        assertThatThrownBy(() -> authService.refresh(login.refreshToken()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("登录已过期");

        authService.logout(refreshed.refreshToken());
        assertThatThrownBy(() -> authService.refresh(refreshed.refreshToken()))
                .isInstanceOf(BusinessException.class);
    }

    private long insertUser(String username, String rawPassword, String displayName, int status) {
        jdbc.update("INSERT INTO sys_user (username, password_hash, display_name, status, token_version) VALUES (?, ?, ?, ?, 0)",
                username, passwordEncoder.encode(rawPassword), displayName, status);
        return jdbc.queryForObject("SELECT id FROM sys_user WHERE username = ?", Long.class, username);
    }

    private <T> T withAuth(Long userId, List<String> authorities, Supplier<T> action) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(String.valueOf(userId))
                .claim("username", "test-" + userId)
                .claim("roles", List.of("ADMIN"))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        List<SimpleGrantedAuthority> granted = authorities.stream().map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, granted, "test-" + userId));
        try {
            return action.get();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
