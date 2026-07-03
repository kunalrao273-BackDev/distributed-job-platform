/* package com.Jobplatform.DistributedJobPlatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DistributedJobPlatformApplication {

     public DistributedJobPlatformApplication() {
         System.out.println(">>> MAIN CLASS LOADED <<<");
     }

	public static void main(String[] args) {
		//SpringApplication.run(DistributedJobPlatformApplication.class, args);
        System.out.println(">>> MAIN METHOD STARTED <<<");
        SpringApplication.run(DistributedJobPlatformApplication.class, args);
    }

	} */

/*
package com.Jobplatform.DistributedJobPlatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import com.Jobplatform.DistributedJobPlatform.config.RabbitMQConfig;

import com.Jobplatform.DistributedJobPlatform.config.RabbitMQConfig;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Queue;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@Import(RabbitMQConfig.class)
public class DistributedJobPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(DistributedJobPlatformApplication.class, args);
    }

    @Bean
    ApplicationRunner runner(ApplicationContext ctx) {
        return args -> {
            System.out.println(
                    "RabbitTemplate bean exists: "
                            + ctx.containsBean("rabbitTemplate")
            );
            System.out.println(
                    "RabbitAdmin bean exists: "
                            + ctx.containsBean("amqpAdmin")
            );
            System.out.println(
                    "ConnectionFactory bean exists: "
                            + ctx.containsBean("rabbitConnectionFactory")
            );
        };
    }
    @Bean
    ApplicationRunner rabbitTestRunner(
            org.springframework.amqp.core.AmqpAdmin admin) {

        return args -> {
            System.out.println("Declaring queue manually...");
            admin.declareQueue(
                    new org.springframework.amqp.core.Queue(
                            "manual.queue", true));
        };
    }

    @Bean
    CommandLineRunner test(AmqpAdmin admin) {
        return args -> {
            System.out.println("ADMIN = " + admin);
            admin.declareQueue(new Queue("manual.queue"));
            System.out.println("MANUAL QUEUE DECLARED");
        };
    }
}          */

package com.Jobplatform.DistributedJobPlatform;

import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableJpaRepositories(basePackages = "com.Jobplatform.DistributedJobPlatform.repository")
public class DistributedJobPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                DistributedJobPlatformApplication.class,
                args
        );
    }



    @Bean
    ApplicationRunner rabbitCheck(ApplicationContext ctx) {
        return args -> {
            System.out.println(
                    "Queues = " +
                            ctx.getBeansOfType(
                                    org.springframework.amqp.core.Queue.class
                            )
            );
        };
    }

    @Bean
    ApplicationRunner rabbitInit(AmqpAdmin admin) {
        return args -> {
            System.out.println("Initializing RabbitAdmin...");
            ((org.springframework.amqp.rabbit.core.RabbitAdmin) admin)
                    .initialize();
        };
    }
}
