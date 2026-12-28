package com.gym.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password
    ) {
    }

    public record UserInfo(
            Long id,
            String username,
            String displayName,
            String phone,
            List<String> roles,
            List<String> permissions
    ) {
    }

    public record AuthResult(
            String accessToken,
            long expiresIn,
            String refreshToken,
            UserInfo user
    ) {
    }

    public record TokenResponse(
            String accessToken,
            long expiresIn,
            UserInfo user
    ) {
    }
}
