package com.Jobplatform.DistributedJobPlatform.dto;

import com.Jobplatform.DistributedJobPlatform.entity.Tenant;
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
public class TenantDTO {

    private UUID id;
    private String tenantName;
    private String contactEmail;
    private Boolean isActive;
    private Integer rateLimitPerMinute;
    private Integer maxConcurrentJobs;
    private LocalDateTime createdAt;

    public static TenantDTO fromEntity(Tenant tenant) {
        return TenantDTO.builder()
                .id(tenant.getId())
                .tenantName(tenant.getTenantName())
                .contactEmail(tenant.getContactEmail())
                .isActive(tenant.getIsActive())
                .rateLimitPerMinute(tenant.getRateLimitPerMinute())
                .maxConcurrentJobs(tenant.getMaxConcurrentJobs())
                .createdAt(tenant.getCreatedAt())
                .build();
    }
}