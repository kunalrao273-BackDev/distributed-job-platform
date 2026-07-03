package com.Jobplatform.DistributedJobPlatform.dto;

import com.Jobplatform.DistributedJobPlatform.enums.JobPriority;
import com.Jobplatform.DistributedJobPlatform.enums.JobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobSubmitRequest {

    @NotNull(message = "Job type is required")
    private JobType type;

    @NotBlank(message = "Payload is required")
    private String payload;       // JSON string

    @Builder.Default
    private JobPriority priority = JobPriority.MEDIUM;

    private LocalDateTime scheduledAt;

    private Integer maxRetries;

    private Integer ttlSeconds;

    private String idempotencyKey;

    private String callbackUrl;
}