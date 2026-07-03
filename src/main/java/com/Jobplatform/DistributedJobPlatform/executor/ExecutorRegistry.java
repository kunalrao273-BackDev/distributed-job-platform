package com.Jobplatform.DistributedJobPlatform.executor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class ExecutorRegistry {

    private final List<JobExecutor> executors;
    private final Map<String, JobExecutor> registry = new HashMap<>();

    public ExecutorRegistry(List<JobExecutor> executors) {
        this.executors = executors;
    }

    @PostConstruct
    public void buildRegistry() {
        for (JobExecutor executor : executors) {
            String type = executor.getSupportedType();
            if (registry.containsKey(type)) {
                throw new IllegalStateException(
                        "Duplicate executor registered for job type: " + type
                );
            }
            registry.put(type, executor);
            log.info("Registered executor [{}] for job type [{}]",
                    executor.getClass().getSimpleName(), type);
        }
        log.info("ExecutorRegistry initialized with {} executor(s)", registry.size());
    }

    public JobExecutor getExecutor(String jobType) {
        JobExecutor executor = registry.get(jobType);
        if (executor == null) {
            throw new IllegalArgumentException("No executor registered for job type: " + jobType);
        }
        return executor;
    }

    public boolean hasExecutor(String jobType) {
        return registry.containsKey(jobType);
    }
}