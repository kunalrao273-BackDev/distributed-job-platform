package com.Jobplatform.DistributedJobPlatform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsDTO {

    private long totalSubmitted;
    private long totalSucceeded;
    private long totalFailed;
    private double successRatePercent;
    private double avgExecutionTimeMs;

    public static AnalyticsDTO fromSummary(com.Jobplatform.DistributedJobPlatform.service.AnalyticsService.AnalyticsSummary summary) {
        return AnalyticsDTO.builder()
                .totalSubmitted(summary.totalSubmitted())
                .totalSucceeded(summary.totalSucceeded())
                .totalFailed(summary.totalFailed())
                .successRatePercent(summary.successRatePercent())
                .avgExecutionTimeMs(summary.avgExecutionTimeMs())
                .build();
    }
}