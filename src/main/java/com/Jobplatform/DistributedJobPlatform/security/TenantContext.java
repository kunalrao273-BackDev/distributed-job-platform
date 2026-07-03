package com.Jobplatform.DistributedJobPlatform.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantContext {

    private UUID tenantId;
    private String tenantName;
    private Integer rateLimitPerMinute;
    private Integer maxConcurrentJobs;
    private Boolean isActive;
}