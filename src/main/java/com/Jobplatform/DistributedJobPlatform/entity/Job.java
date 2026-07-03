package com.Jobplatform.DistributedJobPlatform.entity;

import com.Jobplatform.DistributedJobPlatform.enums.JobPriority;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import com.Jobplatform.DistributedJobPlatform.enums.JobType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "jobs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobType type;


    @Column(columnDefinition = "TEXT")
    private String payload;          // JSON string of job-specific data

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private JobPriority priority = JobPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private JobStatus status = JobStatus.PENDING;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "idempotency_key", unique = true)
    private String idempotencyKey;

    @Column(name = "scheduled_at")
    private LocalDateTime scheduledAt;       // null = run immediately

    @Column(name = "ttl_seconds")
    private Integer ttlSeconds;              // null = no expiry

    @Column(name = "max_retries")
    @Builder.Default
    private Integer maxRetries = 3;

    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;

    @Column(name = "worker_id")
    private String workerId;             // which worker is/was processing this

    @Column(name = "callback_url")
    private String callbackUrl;          // webhook to notify on completion

    @Column(name = "chain_id")
    private UUID chainId;                // null if not part of a chain

    @Column(name = "chain_step_order")
    private Integer chainStepOrder;


    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}