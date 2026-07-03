package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.config.GroqConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.Jobplatform.DistributedJobPlatform.executor.JobExecutionException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class GroqClientService {

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final GroqConfig groqConfig;

    public GroqClientService(ObjectMapper objectMapper,
                             RestTemplate restTemplate,
                             GroqConfig groqConfig) {
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplate;
        this.groqConfig = groqConfig;
    }

    /**
     * Sends a single-turn prompt to Groq and returns the model's text response.
     * Shared by every executor that needs an LLM call - currently
     * PdfInsightExecutor and TextSummarizerExecutor.
     */
    public String complete(String prompt) throws JobExecutionException {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(groqConfig.getApiKey());

            GroqRequest requestBody = new GroqRequest(
                    groqConfig.getModel(),
                    new GroqMessage[]{ new GroqMessage("user", prompt) }
            );

            String requestJson = objectMapper.writeValueAsString(requestBody);
            HttpEntity<String> request = new HttpEntity<>(requestJson, headers);

            String response = restTemplate.postForObject(groqConfig.getBaseUrl(), request, String.class);

            JsonNode responseNode = objectMapper.readTree(response);
            return responseNode.get("choices").get(0).get("message").get("content").asText();

        } catch (Exception e) {
            throw new JobExecutionException("Groq API call failed: " + e.getMessage(), e);
        }
    }

    private record GroqMessage(String role, String content) {}
    private record GroqRequest(String model, GroqMessage[] messages) {}
}