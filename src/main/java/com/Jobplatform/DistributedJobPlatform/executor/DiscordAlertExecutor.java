package com.Jobplatform.DistributedJobPlatform.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class DiscordAlertExecutor implements JobExecutor {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public DiscordAlertExecutor(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public String getSupportedType() {
        return "DISCORD_ALERT";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);

            String webhookUrl = node.get("webhookUrl").asText();
            String message = node.get("message").asText();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            String body = String.format("{\"content\":\"%s\"}", escapeJson(message));
            HttpEntity<String> request = new HttpEntity<>(body, headers);

            restTemplate.postForEntity(webhookUrl, request, String.class);

            return JobExecutionResult.builder()
                    .success(true)
                    .resultData(String.format("{\"delivered\":true,\"message\":\"%s\"}", escapeJson(message)))
                    .message("Discord alert delivered successfully")
                    .build();

        } catch (Exception e) {
            throw new JobExecutionException("Failed to send Discord alert: " + e.getMessage(), e);
        }
    }

    private String escapeJson(String text) {
        return text.replace("\"", "\\\"").replace("\n", "\\n");
    }
}