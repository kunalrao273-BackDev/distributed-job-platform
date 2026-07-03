package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.ChainStep;
import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.entity.JobChain;
import com.Jobplatform.DistributedJobPlatform.entity.JobResult;
import com.Jobplatform.DistributedJobPlatform.enums.ChainStatus;
import com.Jobplatform.DistributedJobPlatform.enums.JobPriority;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import com.Jobplatform.DistributedJobPlatform.repository.ChainStepRepository;
import com.Jobplatform.DistributedJobPlatform.repository.JobChainRepository;
import com.Jobplatform.DistributedJobPlatform.security.TenantContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class JobChainService {

    private final JobChainRepository jobChainRepository;
    private final ChainStepRepository chainStepRepository;
    private final JobService jobService;
    private final JobResultService jobResultService;

    public JobChainService(JobChainRepository jobChainRepository,
                           ChainStepRepository chainStepRepository,
                           JobService jobService,
                           JobResultService jobResultService) {
        this.jobChainRepository = jobChainRepository;
        this.chainStepRepository = chainStepRepository;
        this.jobService = jobService;
        this.jobResultService = jobResultService;
    }

    /**
     * Creates a chain and all its step definitions upfront, then
     * immediately submits the first step's job. Subsequent steps
     * get created and submitted one at a time as each prior step completes.
     */
    public JobChain createChain(String chainName, List<ChainStep> stepDefinitions) {
        JobChain chain = JobChain.builder()
                .chainName(chainName)
                .tenantId(TenantContextHolder.getTenantId())
                .status(ChainStatus.PENDING)
                .currentStepOrder(0)
                .totalSteps(stepDefinitions.size())
                .build();

        JobChain savedChain = jobChainRepository.save(chain);

        for (ChainStep stepDef : stepDefinitions) {
            stepDef.setChainId(savedChain.getId());
            chainStepRepository.save(stepDef);
        }

        log.info("Chain [{}] created with {} steps", savedChain.getId(), stepDefinitions.size());

        startNextStep(savedChain.getId(), 1, null);

        return savedChain;
    }

    /**
     * Called by JobWorker when a job that belongs to a chain completes
     * successfully. Advances the chain to the next step, resolving any
     * payload template placeholders using the just-completed step's result.
     */
    public void advanceChain(UUID chainId, int completedStepOrder) {
        JobChain chain = jobChainRepository.findById(chainId)
                .orElseThrow(() -> new IllegalArgumentException("Chain not found: " + chainId));

        ChainStep completedStep = chainStepRepository.findByChainIdOrderByStepOrderAsc(chainId)
                .stream()
                .filter(s -> s.getStepOrder().equals(completedStepOrder))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Step not found: " + completedStepOrder));

        completedStep.setStepStatus(JobStatus.SUCCESS);
        chainStepRepository.save(completedStep);

        chain.setCurrentStepOrder(completedStepOrder);

        if (completedStepOrder >= chain.getTotalSteps()) {
            chain.setStatus(ChainStatus.COMPLETED);
            chain.setCompletedAt(LocalDateTime.now());
            jobChainRepository.save(chain);
            log.info("Chain [{}] completed - all {} steps finished", chainId, chain.getTotalSteps());
            return;
        }

        jobChainRepository.save(chain);

        JobResult previousResult = jobResultService.getResult(completedStep.getJobId()).orElse(null);
        startNextStep(chainId, completedStepOrder + 1, previousResult);
    }

    /**
     * Marks the chain as FAILED when a step's job exhausts all retries.
     * Called by RetryService/JobWorker instead of advancing if a chained
     * job ends up DEAD rather than SUCCESS.
     */
    public void failChain(UUID chainId, int failedStepOrder, String reason) {
        JobChain chain = jobChainRepository.findById(chainId)
                .orElseThrow(() -> new IllegalArgumentException("Chain not found: " + chainId));

        chain.setStatus(ChainStatus.FAILED);
        chain.setFailureReason("Step " + failedStepOrder + " failed: " + reason);
        jobChainRepository.save(chain);

        log.warn("Chain [{}] failed at step {}: {}", chainId, failedStepOrder, reason);
    }

    private void startNextStep(UUID chainId, int stepOrder, JobResult previousResult) {
        ChainStep step = chainStepRepository.findByChainIdOrderByStepOrderAsc(chainId)
                .stream()
                .filter(s -> s.getStepOrder().equals(stepOrder))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Step not found: " + stepOrder));

        String resolvedPayload = resolvePayloadTemplate(step.getPayloadTemplate(), previousResult);

        Job job = Job.builder()
                .type(step.getJobType())
                .payload(resolvedPayload)
                .priority(JobPriority.MEDIUM)
                .tenantId(TenantContextHolder.getTenantId())
                .chainId(chainId)
                .chainStepOrder(stepOrder)
                .build();

        Job submittedJob = jobService.submitJob(job);

        step.setJobId(submittedJob.getId());
        step.setStepStatus(JobStatus.PENDING);
        chainStepRepository.save(step);

        JobChain chain = jobChainRepository.findById(chainId).orElseThrow();
        if (chain.getStatus() == ChainStatus.PENDING) {
            chain.setStatus(ChainStatus.RUNNING);
            jobChainRepository.save(chain);
        }

        log.info("Chain [{}] step {} started as job [{}]", chainId, stepOrder, submittedJob.getId());
    }

    /**
     * Replaces {{previousResult.fieldName}} placeholders in a step's
     * payload template with actual values from the prior step's JobResult.
     * Simple string substitution - sufficient for this project's needs.
     */
    private String resolvePayloadTemplate(String template, JobResult previousResult) {
        if (previousResult == null || template == null) {
            return template;
        }

        String rawValue = previousResult.getResultData();
        // Escape the value so it's safe to embed inside a JSON string -
        // raw JSON text would otherwise break the enclosing string's syntax
        String escapedValue = rawValue
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");

        return template.replace("{{previousResult.resultData}}", escapedValue);
    }
}