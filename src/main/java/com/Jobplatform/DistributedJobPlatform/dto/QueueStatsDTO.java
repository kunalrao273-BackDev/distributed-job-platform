package com.Jobplatform.DistributedJobPlatform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueueStatsDTO {

    private int criticalDepth;
    private int highDepth;
    private int mediumDepth;
    private int lowDepth;
    private int totalDepth;
    private int activeWorkerCount;
}