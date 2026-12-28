package com.gym.security;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile("test")
public class InMemoryRefreshTokenStore implements RefreshTokenStore {

    private final Map<String, RefreshSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void save(String tokenHash, RefreshSession session, Duration ttl) {
        sessions.put(tokenHash, session);
    }

    @Override
    public synchronized RefreshSession rotate(String oldTokenHash, String newTokenHash, Duration ttl) {
        RefreshSession session = sessions.remove(oldTokenHash);
        if (session == null || session.expiresAtEpochMillis() < System.currentTimeMillis()) {
            return null;
        }
        sessions.put(newTokenHash, session);
        return session;
    }

    @Override
    public void delete(String tokenHash) {
        sessions.remove(tokenHash);
    }
}
