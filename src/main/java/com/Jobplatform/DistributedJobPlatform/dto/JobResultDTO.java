package com.Jobplatform.DistributedJobPlatform.dto;

import com.Jobplatform.DistributedJobPlatform.entity.JobResult;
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
public class JobResultDTO {

    private UUID jobId;
    private String resultData;
    private String outputFilePath;
    private Long executionTimeMs;
    private LocalDateTime createdAt;

    public static JobResultDTO fromEntity(JobResult result) {
        return JobResultDTO.builder()
                .jobId(result.getJobId())
                .resultData(result.getResultData())
                .outputFilePath(result.getOutputFilePath())
                .executionTimeMs(result.getExecutionTimeMs())
                .createdAt(result.getCreatedAt())
                .build();
    }
}