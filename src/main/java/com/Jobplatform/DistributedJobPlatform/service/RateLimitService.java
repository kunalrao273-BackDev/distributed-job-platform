package com.Jobplatform.DistributedJobPlatform.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import com.Jobplatform.DistributedJobPlatform.dto.JobResultDTO;
import com.Jobplatform.DistributedJobPlatform.service.JobResultService;

import java.time.Duration;
import java.util.UUID;

@Service
@Slf4j
public class RateLimitService {

    private static final String KEY_PREFIX = "ratelimit:";
    private final JobResultService jobResultService;

    private final RedisTemplate<String, String> redisTemplate;

    public RateLimitService(RedisTemplate<String, String> redisTemplate,JobResultService jobResultService) {
        this.jobResultService=jobResultService;
        this.redisTemplate = redisTemplate;
    }

    /**
     * Checks if a tenant is within their rate limit for the current minute,
     * and increments their counter if so. Returns true if the request is
     * allowed, false if the tenant has exceeded their limit.
     *
     * Uses a fixed-window counter keyed by tenant + current minute timestamp -
     * simple, fast, and good enough for this project's purposes.
     */
    public boolean tryConsume(UUID tenantId, int rateLimitPerMinute) {
        if (tenantId == null) {
            return true; // no tenant context (e.g. unauthenticated/admin path) - don't rate limit
        }

        long currentMinuteBucket = System.currentTimeMillis() / 60000;
        String redisKey = KEY_PREFIX + tenantId + ":" + currentMinuteBucket;

        Long currentCount = redisTemplate.opsForValue().increment(redisKey);

        if (currentCount != null && currentCount == 1L) {
            // first request in this window - set expiry so the key cleans itself up
            redisTemplate.expire(redisKey, Duration.ofSeconds(70));
        }

        if (currentCount != null && currentCount > rateLimitPerMinute) {
            log.warn("Tenant [{}] exceeded rate limit: {}/{} this minute",
                    tenantId, currentCount, rateLimitPerMinute);
            return false;
        }

        return true;
    }

    public long getCurrentUsage(UUID tenantId) {
        long currentMinuteBucket = System.currentTimeMillis() / 60000;
        String redisKey = KEY_PREFIX + tenantId + ":" + currentMinuteBucket;

        String value = redisTemplate.opsForValue().get(redisKey);
        return value != null ? Long.parseLong(value) : 0L;
    }
}