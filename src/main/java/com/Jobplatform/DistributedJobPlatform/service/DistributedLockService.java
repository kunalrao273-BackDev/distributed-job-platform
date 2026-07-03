package com.Jobplatform.DistributedJobPlatform.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@Slf4j
public class DistributedLockService {

    private static final String LOCK_PREFIX = "lock:job:";

    private final RedisTemplate<String, String> redisTemplate;

    public DistributedLockService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Attempts to acquire a lock on a job for a specific worker.
     * Returns true if this worker now holds the lock.
     * Returns false if another worker already holds it.
     *
     * The lock auto-expires after ttlSeconds even if never explicitly
     * released - this is what protects against a crashed worker
     * holding a job locked forever.
     */
    public boolean acquireLock(UUID jobId, String workerName, long ttlSeconds) {
        String lockKey = LOCK_PREFIX + jobId;

        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, workerName, Duration.ofSeconds(ttlSeconds));

        boolean success = Boolean.TRUE.equals(acquired);

        if (success) {
            log.info("Worker [{}] acquired lock for job [{}] (ttl: {}s)", workerName, jobId, ttlSeconds);
        } else {
            String currentHolder = redisTemplate.opsForValue().get(lockKey);
            log.warn("Worker [{}] failed to acquire lock for job [{}] - already held by [{}]",
                    workerName, jobId, currentHolder);
        }

        return success;
    }

    /**
     * Releases the lock, but only if this worker is the one currently
     * holding it - prevents Worker A from accidentally releasing a lock
     * that Worker B acquired after Worker A's lock already expired.
     */
    public void releaseLock(UUID jobId, String workerName) {
        String lockKey = LOCK_PREFIX + jobId;
        String currentHolder = redisTemplate.opsForValue().get(lockKey);

        if (workerName.equals(currentHolder)) {
            redisTemplate.delete(lockKey);
            log.info("Worker [{}] released lock for job [{}]", workerName, jobId);
        } else {
            log.warn("Worker [{}] tried to release lock for job [{}] but it's held by [{}] - skipping",
                    workerName, jobId, currentHolder);
        }
    }

    public boolean isLocked(UUID jobId) {
        return redisTemplate.hasKey(LOCK_PREFIX + jobId);
    }
}