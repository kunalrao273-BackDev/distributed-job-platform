package com.Jobplatform.DistributedJobPlatform.dto;

import com.Jobplatform.DistributedJobPlatform.entity.DLQEntry;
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
public class DLQEntryDTO {

    private UUID id;
    private UUID jobId;
    private String jobType;
    private String payload;
    private Integer totalAttempts;
    private String lastFailureReason;
    private Boolean isRequeued;
    private LocalDateTime movedToDlqAt;

    public static DLQEntryDTO fromEntity(DLQEntry entry) {
        return DLQEntryDTO.builder()
                .id(entry.getId())
                .jobId(entry.getJobId())
                .jobType(entry.getJobType())
                .payload(entry.getPayload())
                .totalAttempts(entry.getTotalAttempts())
                .lastFailureReason(entry.getLastFailureReason())
                .isRequeued(entry.getIsRequeued())
                .movedToDlqAt(entry.getMovedToDlqAt())
                .build();
    }
}