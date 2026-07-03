package com.Jobplatform.DistributedJobPlatform.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Component
public class HealthCheckExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    public HealthCheckExecutor(ObjectMapper objectMapper, RestTemplate restTemplate) {
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplate;
    }

    @Override
    public String getSupportedType() {
        return "HEALTH_CHECK_MONITOR";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);
            JsonNode urlsNode = node.get("urls");
            String alertWebhookUrl = node.has("alertWebhookUrl") ? node.get("alertWebhookUrl").asText() : null;

            if (urlsNode == null || !urlsNode.isArray() || urlsNode.isEmpty()) {
                throw new JobExecutionException("Payload must contain a non-empty 'urls' array");
            }

            List<String> checkResults = new ArrayList<>();
            List<String> downUrls = new ArrayList<>();
            int upCount = 0;

            for (JsonNode urlNode : urlsNode) {
                String url = urlNode.asText();
                long start = System.currentTimeMillis();
                boolean isUp;
                int statusCode = 0;

                try {
                    ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
                    statusCode = response.getStatusCode().value();
                    isUp = response.getStatusCode().is2xxSuccessful();
                } catch (Exception e) {
                    isUp = false;
                }

                long responseTimeMs = System.currentTimeMillis() - start;

                if (isUp) {
                    upCount++;
                } else {
                    downUrls.add(url);
                }

                checkResults.add(String.format(
                        "{\"url\":\"%s\",\"isUp\":%b,\"statusCode\":%d,\"responseTimeMs\":%d}",
                        url, isUp, statusCode, responseTimeMs));
            }

            if (!downUrls.isEmpty() && alertWebhookUrl != null && !alertWebhookUrl.isBlank()) {
                sendDownAlert(alertWebhookUrl, downUrls);
            }

            String resultJson = String.format(
                    "{\"totalChecked\":%d,\"upCount\":%d,\"downCount\":%d,\"results\":[%s]}",
                    urlsNode.size(), upCount, downUrls.size(), String.join(",", checkResults));

            return JobExecutionResult.builder()
                    .success(true)
                    .resultData(resultJson)
                    .message(String.format("Checked %d URL(s): %d up, %d down",
                            urlsNode.size(), upCount, downUrls.size()))
                    .build();

        } catch (JobExecutionException e) {
            throw e;
        } catch (Exception e) {
            throw new JobExecutionException("Failed to run health checks: " + e.getMessage(), e);
        }
    }

    private void sendDownAlert(String webhookUrl, List<String> downUrls) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            String message = "Health Check Alert: " + downUrls.size() + " URL(s) are DOWN:\\n" +
                    String.join("\\n", downUrls);

            String body = String.format("{\"content\":\"%s\"}", message.replace("\"", "\\\""));
            HttpEntity<String> request = new HttpEntity<>(body, headers);

            restTemplate.postForEntity(webhookUrl, request, String.class);
        } catch (Exception ignored) {
            // alert delivery failure shouldn't fail the health check job itself
        }
    }
}