package com.Jobplatform.DistributedJobPlatform.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "job_metrics")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobMetrics {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "job_type", nullable = false)
    private String jobType;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "bucket_start", nullable = false)
    private LocalDateTime bucketStart;

    @Column(name = "bucket_type", nullable = false)
    private String bucketType;

    @Column(name = "jobs_submitted")
    @Builder.Default
    private Long jobsSubmitted = 0L;

    @Column(name = "jobs_succeeded")
    @Builder.Default
    private Long jobsSucceeded = 0L;

    @Column(name = "jobs_failed")
    @Builder.Default
    private Long jobsFailed = 0L;

    @Column(name = "total_execution_time_ms")
    @Builder.Default
    private Long totalExecutionTimeMs = 0L;
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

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