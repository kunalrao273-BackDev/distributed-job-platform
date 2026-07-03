package com.Jobplatform.DistributedJobPlatform.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import com.Jobplatform.DistributedJobPlatform.service.LiveLogService;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final LiveLogService liveLogService;

    public WebSocketConfig(LiveLogService liveLogService) {
        this.liveLogService = liveLogService;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry
                .addHandler(liveLogService, "/ws/logs/{jobId}")
                .setAllowedOrigins("*");
    }
}