package com.Jobplatform.DistributedJobPlatform.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class IdempotencyService {

    private static final String KEY_PREFIX = "idempotency:";

    private final RedisTemplate<String, String> redisTemplate;

    @Value("${app.idempotency.ttl-seconds:300}")
    private long ttlSeconds;

    public IdempotencyService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Attempts to claim an idempotency key. Returns true if this is the
     * first time this key has been seen (claim successful, proceed).
     * Returns false if the key was already claimed (duplicate, reject).
     */
    public boolean tryClaim(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return true; // no key provided, nothing to deduplicate, always proceed
        }

        String redisKey = KEY_PREFIX + idempotencyKey;

        Boolean wasSet = redisTemplate.opsForValue()
                .setIfAbsent(redisKey, "claimed", Duration.ofSeconds(ttlSeconds));

        return Boolean.TRUE.equals(wasSet);
    }

    public void release(String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            redisTemplate.delete(KEY_PREFIX + idempotencyKey);
        }
    }
}