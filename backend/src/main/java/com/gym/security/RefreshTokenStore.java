package com.gym.security;

import java.time.Duration;

public interface RefreshTokenStore {

    void save(String tokenHash, RefreshSession session, Duration ttl);

    RefreshSession rotate(String oldTokenHash, String newTokenHash, Duration ttl);

    void delete(String tokenHash);
}
