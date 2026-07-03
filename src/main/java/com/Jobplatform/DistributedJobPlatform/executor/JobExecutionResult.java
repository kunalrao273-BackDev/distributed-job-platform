package com.Jobplatform.DistributedJobPlatform.executor;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobExecutionResult {

    private boolean success;

    private String resultData;        // JSON string - structured output

    private String outputFilePath;    // path to generated file, if any

    private String message;           // human-readable summary of what happened
}