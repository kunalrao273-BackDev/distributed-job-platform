package com.Jobplatform.DistributedJobPlatform.dto;

import com.Jobplatform.DistributedJobPlatform.enums.JobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChainSubmitRequest {

    @NotBlank(message = "Chain name is required")
    private String chainName;

    @NotEmpty(message = "At least one step is required")
    private List<StepDefinition> steps;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepDefinition {

        @NotNull
        private JobType jobType;

        @NotBlank(message = "Payload template is required")
        private String payloadTemplate;
    }
}