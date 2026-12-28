package com.gym.controller;

import com.gym.common.ApiResponse;
import com.gym.config.AppProperties;
import com.gym.dto.AuthDtos.AuthResult;
import com.gym.dto.AuthDtos.LoginRequest;
import com.gym.dto.AuthDtos.TokenResponse;
import com.gym.dto.AuthDtos.UserInfo;
import com.gym.security.SecurityUtils;
import com.gym.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AppProperties properties;

    public AuthController(AuthService authService, AppProperties properties) {
        this.authService = authService;
        this.properties = properties;
    }

    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request,
                                            HttpServletResponse response) {
        AuthResult result = authService.login(request);
        writeRefreshCookie(response, result.refreshToken(), properties.getSecurity().getJwt().getRefreshTokenTtl());
        return ApiResponse.ok(toTokenResponse(result));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        AuthResult result = authService.refresh(readRefreshToken(request));
        writeRefreshCookie(response, result.refreshToken(), properties.getSecurity().getJwt().getRefreshTokenTtl());
        return ApiResponse.ok(toTokenResponse(result));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(readRefreshToken(request));
        clearRefreshCookie(response);
        return ApiResponse.ok();
    }

    @GetMapping("/me")
    public ApiResponse<UserInfo> me() {
        return ApiResponse.ok(authService.currentUser(SecurityUtils.currentUserId()));
    }

    private TokenResponse toTokenResponse(AuthResult result) {
        return new TokenResponse(result.accessToken(), result.expiresIn(), result.user());
    }

    private String readRefreshToken(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        String cookieName = properties.getSecurity().getCookie().getRefreshName();
        for (Cookie cookie : request.getCookies()) {
            if (cookieName.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void writeRefreshCookie(HttpServletResponse response, String token, Duration maxAge) {
        AppProperties.Cookie cookie = properties.getSecurity().getCookie();
        ResponseCookie value = ResponseCookie.from(cookie.getRefreshName(), token)
                .httpOnly(true)
                .secure(cookie.isSecure())
                .sameSite(cookie.getSameSite())
                .path(cookie.getPath())
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, value.toString());
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        AppProperties.Cookie cookie = properties.getSecurity().getCookie();
        ResponseCookie value = ResponseCookie.from(cookie.getRefreshName(), "")
                .httpOnly(true)
                .secure(cookie.isSecure())
                .sameSite(cookie.getSameSite())
                .path(cookie.getPath())
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, value.toString());
    }
}
