package com.gym.security;

import com.gym.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.HashSet;
import java.util.Set;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static CurrentUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)
                || !authentication.isAuthenticated()) {
            throw BusinessException.unauthorized("请先登录");
        }
        Jwt jwt = jwtAuthentication.getToken();
        Long userId = Long.valueOf(jwt.getSubject());
        String username = jwt.getClaimAsString("username");
        Set<String> roles = new HashSet<>(jwt.getClaimAsStringList("roles"));
        Set<String> permissions = new HashSet<>();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            permissions.add(authority.getAuthority());
        }
        return new CurrentUser(userId, username, roles, permissions);
    }

    public static Long currentUserId() {
        return currentUser().id();
    }

    public static Long currentUserIdOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)
                || !authentication.isAuthenticated()) {
            return null;
        }
        return Long.valueOf(jwtAuthentication.getToken().getSubject());
    }
}
