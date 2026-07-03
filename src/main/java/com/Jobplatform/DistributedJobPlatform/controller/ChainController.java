package com.Jobplatform.DistributedJobPlatform.controller;

import com.Jobplatform.DistributedJobPlatform.dto.ChainSubmitRequest;
import com.Jobplatform.DistributedJobPlatform.entity.ChainStep;
import com.Jobplatform.DistributedJobPlatform.entity.JobChain;
import com.Jobplatform.DistributedJobPlatform.repository.ChainStepRepository;
import com.Jobplatform.DistributedJobPlatform.repository.JobChainRepository;
import com.Jobplatform.DistributedJobPlatform.service.JobChainService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chains")
public class ChainController {

    private final JobChainService jobChainService;
    private final JobChainRepository jobChainRepository;
    private final ChainStepRepository chainStepRepository;

    public ChainController(JobChainService jobChainService,
                           JobChainRepository jobChainRepository,
                           ChainStepRepository chainStepRepository) {
        this.jobChainService = jobChainService;
        this.jobChainRepository = jobChainRepository;
        this.chainStepRepository = chainStepRepository;
    }

    @PostMapping
    public ResponseEntity<JobChain> submitChain(@Valid @RequestBody ChainSubmitRequest request) {
        List<ChainStep> stepEntities = request.getSteps().stream()
                .map(this::toStepEntity)
                .collect(Collectors.toList());

        // Set stepOrder based on position in the list - 1-indexed
        for (int i = 0; i < stepEntities.size(); i++) {
            stepEntities.get(i).setStepOrder(i + 1);
        }

        JobChain chain = jobChainService.createChain(request.getChainName(), stepEntities);
        return ResponseEntity.status(HttpStatus.CREATED).body(chain);
    }

    @GetMapping("/{chainId}")
    public ResponseEntity<JobChain> getChain(@PathVariable UUID chainId) {
        return jobChainRepository.findById(chainId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{chainId}/steps")
    public ResponseEntity<List<ChainStep>> getChainSteps(@PathVariable UUID chainId) {
        return ResponseEntity.ok(chainStepRepository.findByChainIdOrderByStepOrderAsc(chainId));
    }

    private ChainStep toStepEntity(ChainSubmitRequest.StepDefinition stepDef) {
        return ChainStep.builder()
                .jobType(stepDef.getJobType())
                .payloadTemplate(stepDef.getPayloadTemplate())
                .build();
    }
}