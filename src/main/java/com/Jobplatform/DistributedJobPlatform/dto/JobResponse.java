package com.Jobplatform.DistributedJobPlatform.dto;

import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.enums.JobPriority;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import com.Jobplatform.DistributedJobPlatform.enums.JobType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobResponse {

    private UUID id;
    private JobType type;
    private JobStatus status;
    private JobPriority priority;
    private Integer retryCount;
    private Integer maxRetries;
    private String failureReason;
    private LocalDateTime scheduledAt;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    public static JobResponse fromEntity(Job job) {
        return JobResponse.builder()
                .id(job.getId())
                .type(job.getType())
                .status(job.getStatus())
                .priority(job.getPriority())
                .retryCount(job.getRetryCount())
                .maxRetries(job.getMaxRetries())
                .failureReason(job.getFailureReason())
                .scheduledAt(job.getScheduledAt())
                .createdAt(job.getCreatedAt())
                .completedAt(job.getCompletedAt())
                .build();
    }
}