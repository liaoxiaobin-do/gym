package com.gym.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@Profile("!test")
public class RedisRefreshTokenStore implements RefreshTokenStore {

    private static final String KEY_PREFIX = "gym:auth:refresh:";

    private final StringRedisTemplate redisTemplate;

    public RedisRefreshTokenStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void save(String tokenHash, RefreshSession session, Duration ttl) {
        redisTemplate.opsForValue().set(key(tokenHash), serialize(session), ttl);
    }

    @Override
    public RefreshSession rotate(String oldTokenHash, String newTokenHash, Duration ttl) {
        String value = redisTemplate.opsForValue().getAndDelete(key(oldTokenHash));
        if (value == null) {
            return null;
        }
        RefreshSession session = deserialize(value);
        redisTemplate.opsForValue().set(key(newTokenHash), value, ttl);
        return session;
    }

    @Override
    public void delete(String tokenHash) {
        redisTemplate.delete(key(tokenHash));
    }

    private String key(String tokenHash) {
        return KEY_PREFIX + tokenHash;
    }

    private String serialize(RefreshSession session) {
        return session.userId() + "|" + session.username() + "|" + session.expiresAtEpochMillis();
    }

    private RefreshSession deserialize(String value) {
        String[] parts = value.split("\\|", 3);
        if (parts.length != 3) {
            throw new IllegalStateException("Invalid refresh session");
        }
        return new RefreshSession(Long.valueOf(parts[0]), parts[1], Long.parseLong(parts[2]));
    }
}
