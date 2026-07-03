package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.JobResult;
import com.Jobplatform.DistributedJobPlatform.repository.JobResultRepository;
import com.Jobplatform.DistributedJobPlatform.executor.JobExecutionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class JobResultService {

    private final JobResultRepository jobResultRepository;

    public JobResultService(JobResultRepository jobResultRepository) {
        this.jobResultRepository = jobResultRepository;
    }

    /**
     * Saves the output of a successfully completed job.
     * Called by JobWorker immediately after an executor returns successfully.
     */
    public JobResult saveResult(UUID jobId, JobExecutionResult executionResult, long executionTimeMs) {
        JobResult result = JobResult.builder()
                .jobId(jobId)
                .resultData(executionResult.getResultData())
                .outputFilePath(executionResult.getOutputFilePath())
                .executionTimeMs(executionTimeMs)
                .build();

        JobResult saved = jobResultRepository.save(result);
        log.info("Saved result for job [{}], execution time: {}ms", jobId, executionTimeMs);
        return saved;
    }

    public Optional<JobResult> getResult(UUID jobId) {
        return jobResultRepository.findByJobId(jobId);
    }
}