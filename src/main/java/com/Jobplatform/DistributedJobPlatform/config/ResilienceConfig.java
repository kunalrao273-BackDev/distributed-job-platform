package com.Jobplatform.DistributedJobPlatform.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class ResilienceConfig {

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerConfig defaultConfig = CircuitBreakerConfig.custom()
                .failureRateThreshold(50)                          // open if 50%+ of calls fail
                .slidingWindowSize(5)                              // look at last 5 calls
                .waitDurationInOpenState(Duration.ofSeconds(30))   // stay OPEN for 30s
                .permittedNumberOfCallsInHalfOpenState(1)          // 1 trial call in HALF_OPEN
                .minimumNumberOfCalls(5)                           // need 5 calls before evaluating
                .build();

        return CircuitBreakerRegistry.of(defaultConfig);
    }
}