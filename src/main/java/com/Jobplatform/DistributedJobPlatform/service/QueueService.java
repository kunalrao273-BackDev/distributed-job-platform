package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.config.RabbitMQConfig;
import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.enums.JobPriority;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class QueueService {

    private final RabbitTemplate rabbitTemplate;

    public QueueService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Publishes a job's ID onto the correct priority queue.
     * We send only the job ID, not the full payload - the worker
     * will fetch the full Job from the database using this ID.
     */
    public void publishJob(Job job) {
        String routingKey = resolveRoutingKey(job.getPriority());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.JOB_EXCHANGE,
                routingKey,
                job.getId().toString()
        );

        log.info("Published job [{}] to routing key [{}] with priority [{}]",
                job.getId(), routingKey, job.getPriority());
    }

    private String resolveRoutingKey(JobPriority priority) {
        return switch (priority) {
            case CRITICAL -> RabbitMQConfig.ROUTING_CRITICAL;
            case HIGH -> RabbitMQConfig.ROUTING_HIGH;
            case MEDIUM -> RabbitMQConfig.ROUTING_MEDIUM;
            case LOW -> RabbitMQConfig.ROUTING_LOW;
        };
    }
}