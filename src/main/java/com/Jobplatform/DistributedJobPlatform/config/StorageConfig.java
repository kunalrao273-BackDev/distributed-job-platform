package com.Jobplatform.DistributedJobPlatform.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;

import java.io.File;

@Configuration
@Slf4j
public class StorageConfig {

    @Value("${app.storage.path}")
    private String storagePath;

    @PostConstruct
    public void ensureStorageDirectoryExists() {
        File dir = new File(storagePath);
        if (!dir.exists()) {
            boolean created = dir.mkdirs();
            log.info("Storage directory did not exist. Created: {} -> success: {}", storagePath, created);
        } else {
            log.info("Storage directory verified at: {}", storagePath);
        }
    }

    @Bean
    public String storagePath() {
        return storagePath;
    }
}