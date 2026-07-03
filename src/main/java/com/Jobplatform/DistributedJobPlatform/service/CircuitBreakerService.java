package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.enums.CircuitBreakerState;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class CircuitBreakerService {

    private final CircuitBreakerRegistry registry;

    public CircuitBreakerService(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    /**
     * Returns the circuit breaker for a given job type, creating one
     * from the default config if it doesn't exist yet. Each job type
     * gets its own independent breaker instance.
     */
    private CircuitBreaker getBreaker(String jobType) {
        return registry.circuitBreaker(jobType);
    }

    /**
     * Checks if a job type's circuit is currently OPEN (blocked).
     * Called by JobWorker before attempting to execute a job -
     * if blocked, the job goes straight back to RETRYING without
     * even attempting execution.
     */
    public boolean isBlocked(String jobType) {
        CircuitBreaker breaker = getBreaker(jobType);
        boolean blocked = breaker.getState() == CircuitBreaker.State.OPEN;

        if (blocked) {
            log.warn("Circuit breaker for job type [{}] is OPEN - blocking execution", jobType);
        }

        return blocked;
    }

    /**
     * Records a successful execution against this job type's breaker.
     * Called by JobWorker after an executor returns successfully.
     */
    public void recordSuccess(String jobType, long executionTimeMs) {
        getBreaker(jobType).onSuccess(executionTimeMs, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    /**
     * Records a failed execution against this job type's breaker.
     * Called by JobWorker after an executor throws JobExecutionException.
     */
    public void recordFailure(String jobType, long executionTimeMs, Throwable throwable) {
        getBreaker(jobType).onError(executionTimeMs, java.util.concurrent.TimeUnit.MILLISECONDS, throwable);

        if (getBreaker(jobType).getState() == CircuitBreaker.State.OPEN) {
            log.warn("Circuit breaker for job type [{}] just tripped OPEN", jobType);
        }
    }

    /**
     * Maps Resilience4j's internal state onto our own dashboard-facing
     * enum, keeping the dashboard layer decoupled from the library's types.
     */
    public CircuitBreakerState getDashboardState(String jobType) {
        CircuitBreaker.State state = getBreaker(jobType).getState();
        return switch (state) {
            case OPEN, FORCED_OPEN -> CircuitBreakerState.OPEN;
            case HALF_OPEN -> CircuitBreakerState.HALF_OPEN;
            default -> CircuitBreakerState.CLOSED;
        };
    }

    /**
     * Returns the current state of every job type's breaker that has
     * been created so far - for the admin dashboard's circuit breaker panel.
     */
    public Map<String, CircuitBreakerState> getAllBreakerStates() {
        Map<String, CircuitBreakerState> states = new HashMap<>();
        registry.getAllCircuitBreakers().forEach(breaker ->
                states.put(breaker.getName(), getDashboardState(breaker.getName())));
        return states;
    }
}