 package com.Jobplatform.DistributedJobPlatform.config;

//import com.rabbitmq.client.ConnectionFactory;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;


@Configuration
public class RabbitMQConfig {

    public static final String JOB_EXCHANGE = "job.exchange";

    public static final String QUEUE_CRITICAL = "job.queue.critical";
    public static final String QUEUE_HIGH = "job.queue.high";
    public static final String QUEUE_MEDIUM = "job.queue.medium";
    public static final String QUEUE_LOW = "job.queue.low";

    public static final String ROUTING_CRITICAL = "job.critical";
    public static final String ROUTING_HIGH = "job.high";
    public static final String ROUTING_MEDIUM = "job.medium";
    public static final String ROUTING_LOW = "job.low";

    @Bean
    public TopicExchange jobExchange() {
        return new TopicExchange(JOB_EXCHANGE);
    }

    /*
    @Bean
    public Queue criticalQueue() {
        return new Queue(QUEUE_CRITICAL, true); // durable = true, survives broker restart
    }

    @Bean
    public Queue highQueue() {
        return new Queue(QUEUE_HIGH, true);
    }

    @Bean
    public Queue mediumQueue() {
        return new Queue(QUEUE_MEDIUM, true);
    }

    @Bean
    public Queue lowQueue() {
        return new Queue(QUEUE_LOW, true);
    }
*/
    @Bean
    public Queue criticalQueue() {
        System.out.println("Creating criticalQueue bean");
        return new Queue(QUEUE_CRITICAL, true);
    }

    @Bean
    public Queue highQueue() {
        System.out.println("Creating highQueue bean");
        return new Queue(QUEUE_HIGH, true);
    }

    @Bean
    public Queue mediumQueue() {
        System.out.println("Creating mediumQueue bean");
        return new Queue(QUEUE_MEDIUM, true);
    }

    @Bean
    public Queue lowQueue() {
        System.out.println("Creating lowQueue bean");
        return new Queue(QUEUE_LOW, true);
    }

    @Bean
    public Binding bindCritical(Queue criticalQueue, TopicExchange jobExchange) {
        return BindingBuilder.bind(criticalQueue).to(jobExchange).with(ROUTING_CRITICAL);
    }

    @Bean
    public Binding bindHigh(Queue highQueue, TopicExchange jobExchange) {
        return BindingBuilder.bind(highQueue).to(jobExchange).with(ROUTING_HIGH);
    }

    @Bean
    public Binding bindMedium(Queue mediumQueue, TopicExchange jobExchange) {
        return BindingBuilder.bind(mediumQueue).to(jobExchange).with(ROUTING_MEDIUM);
    }

    @Bean
    public Binding bindLow(Queue lowQueue, TopicExchange jobExchange) {
        return BindingBuilder.bind(lowQueue).to(jobExchange).with(ROUTING_LOW);
    }
/*
    @Bean
    public AmqpAdmin amqpAdmin(ConnectionFactory connectionFactory) {
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        admin.setAutoStartup(true);
        return admin;
    }   */

    @Bean
    public RabbitAdmin amqpAdmin(ConnectionFactory connectionFactory) {
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        admin.setAutoStartup(true);
        return admin;
    }

    }







