package com.Jobplatform.DistributedJobPlatform.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "dlq_entries")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DLQEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "job_id", nullable = false)
    private UUID jobId;

    @Column(name = "job_type", nullable = false)
    private String jobType;


    @Column(name = "payload", columnDefinition = "TEXT")
    private String payload;
    @Column(name = "total_attempts")
    private Integer totalAttempts;


    @Column(name = "last_failure_reason", columnDefinition = "TEXT")
    private String lastFailureReason;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "is_requeued")
    @Builder.Default
    private Boolean isRequeued = false;

    @Column(name = "requeued_at")
    private LocalDateTime requeuedAt;

    @Column(name = "moved_to_dlq_at")
    private LocalDateTime movedToDlqAt;

    @PrePersist
    protected void onCreate() {
        movedToDlqAt = LocalDateTime.now();
    }
}