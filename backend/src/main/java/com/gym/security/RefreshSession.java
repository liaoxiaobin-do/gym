package com.gym.security;

public record RefreshSession(Long userId, String username, long expiresAtEpochMillis) {
}
