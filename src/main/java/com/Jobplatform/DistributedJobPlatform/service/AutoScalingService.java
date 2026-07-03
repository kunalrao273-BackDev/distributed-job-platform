package com.Jobplatform.DistributedJobPlatform.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import com.Jobplatform.DistributedJobPlatform.config.RabbitMQConfig;

@Service
@Slf4j
public class AutoScalingService {

    private final ThreadPoolTaskExecutor jobExecutorPool;
    private final RabbitAdmin rabbitAdmin;

    @Value("${app.worker.min}")
    private int minWorkers;

    @Value("${app.worker.max}")
    private int maxWorkers;

    private static final int SCALE_UP_THRESHOLD = 50;
    private static final int SCALE_DOWN_THRESHOLD = 10;

    private LocalDateTimeHolder lastScaleAction = new LocalDateTimeHolder();
    private static final long COOLDOWN_SECONDS = 30;

    public AutoScalingService(@Qualifier("jobExecutorPool") ThreadPoolTaskExecutor jobExecutorPool,
                              RabbitAdmin rabbitAdmin) {
        this.jobExecutorPool = jobExecutorPool;
        this.rabbitAdmin = rabbitAdmin;
    }

    /**
     * Called by AutoScalingScheduler every 10s. Checks total queue depth
     * across all 4 priority queues and scales the worker pool up or down
     * within configured min/max bounds, respecting a cooldown period to
     * prevent rapid flapping.
     */
    public void evaluateScaling() {
        int totalDepth = getTotalQueueDepth();
        int currentPoolSize = jobExecutorPool.getCorePoolSize();

        if (isInCooldown()) {
            return;
        }

        if (totalDepth > SCALE_UP_THRESHOLD && currentPoolSize < maxWorkers) {
            int newSize = Math.min(currentPoolSize + 2, maxWorkers);
            scaleTo(newSize, "scale up", totalDepth);
        } else if (totalDepth < SCALE_DOWN_THRESHOLD && currentPoolSize > minWorkers) {
            int newSize = Math.max(currentPoolSize - 1, minWorkers);
            scaleTo(newSize, "scale down", totalDepth);
        }
    }

    private void scaleTo(int newSize, String direction, int queueDepth) {
        jobExecutorPool.setCorePoolSize(newSize);
        jobExecutorPool.setMaxPoolSize(Math.max(newSize, jobExecutorPool.getMaxPoolSize()));
        lastScaleAction.set(java.time.LocalDateTime.now());

        log.info("Auto-scaled worker pool [{}] to {} workers (queue depth: {})",
                direction, newSize, queueDepth);
    }

    private boolean isInCooldown() {
        java.time.LocalDateTime last = lastScaleAction.get();
        if (last == null) return false;
        return last.plusSeconds(COOLDOWN_SECONDS).isAfter(java.time.LocalDateTime.now());
    }

    private int getTotalQueueDepth() {
        int critical = getQueueDepth(RabbitMQConfig.QUEUE_CRITICAL);
        int high = getQueueDepth(RabbitMQConfig.QUEUE_HIGH);
        int medium = getQueueDepth(RabbitMQConfig.QUEUE_MEDIUM);
        int low = getQueueDepth(RabbitMQConfig.QUEUE_LOW);
        return critical + high + medium + low;
    }

    private int getQueueDepth(String queueName) {
        var properties = rabbitAdmin.getQueueProperties(queueName);
        if (properties == null) return 0;
        Object count = properties.get(RabbitAdmin.QUEUE_MESSAGE_COUNT);
        return count != null ? (Integer) count : 0;
    }

    public int getCurrentWorkerCount() {
        return jobExecutorPool.getCorePoolSize();
    }

    /**
     * Small mutable holder for the last scale timestamp - avoids needing
     * an AtomicReference import just for this one field.
     */
    private static class LocalDateTimeHolder {
        private java.time.LocalDateTime value;
        void set(java.time.LocalDateTime v) { this.value = v; }
        java.time.LocalDateTime get() { return value; }
    }
}