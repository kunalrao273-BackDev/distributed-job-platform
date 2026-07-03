package com.Jobplatform.DistributedJobPlatform.executor;

import com.Jobplatform.DistributedJobPlatform.repository.JobAuditLogRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DatabaseCleanupExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final JobAuditLogRepository jobAuditLogRepository;

    public DatabaseCleanupExecutor(ObjectMapper objectMapper,
                                   JobAuditLogRepository jobAuditLogRepository) {
        this.objectMapper = objectMapper;
        this.jobAuditLogRepository = jobAuditLogRepository;
    }

    @Override
    public String getSupportedType() {
        return "DATABASE_CLEANUP";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);
            int olderThanDays = node.has("olderThanDays") ? node.get("olderThanDays").asInt() : 30;

            LocalDateTime cutoff = LocalDateTime.now().minusDays(olderThanDays);

            int deletedCount = jobAuditLogRepository.deleteByCreatedAtBefore(cutoff);

            String resultJson = String.format("{\"deletedCount\":%d,\"olderThanDays\":%d,\"cutoffDate\":\"%s\"}",
                    deletedCount, olderThanDays, cutoff);

            return JobExecutionResult.builder()
                    .success(true)
                    .resultData(resultJson)
                    .message(String.format("Cleaned up %d audit log row(s) older than %d days",
                            deletedCount, olderThanDays))
                    .build();

        } catch (Exception e) {
            throw new JobExecutionException("Failed to clean up database: " + e.getMessage(), e);
        }
    }
}