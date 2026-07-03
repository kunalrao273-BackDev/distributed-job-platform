package com.Jobplatform.DistributedJobPlatform.executor;

import com.Jobplatform.DistributedJobPlatform.service.GroqClientService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

@Component
public class TextSummarizerExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final GroqClientService groqClientService;

    private static final int MAX_CHARS_TO_SEND = 6000;

    public TextSummarizerExecutor(ObjectMapper objectMapper,
                                  GroqClientService groqClientService) {
        this.objectMapper = objectMapper;
        this.groqClientService = groqClientService;
    }

    @Override
    public String getSupportedType() {
        return "TEXT_SUMMARIZER";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);

            String rawText;
            if (node.has("url")) {
                String url = node.get("url").asText();
                rawText = Jsoup.connect(url).timeout(10000).get().text();
            } else if (node.has("text")) {
                rawText = node.get("text").asText();
            } else {
                throw new JobExecutionException("Payload must contain either 'text' or 'url'");
            }

            if (rawText == null || rawText.isBlank()) {
                throw new JobExecutionException("No text content found to summarize");
            }

            String truncatedText = rawText.length() > MAX_CHARS_TO_SEND
                    ? rawText.substring(0, MAX_CHARS_TO_SEND)
                    : rawText;

            String prompt = "Summarize the following text in 3-4 sentences covering its overall purpose and main subject. " +
                    "Then list 3-5 additional specific details, facts, or notable points that were NOT already mentioned " +
                    "in your summary - do not repeat information. Also identify the overall sentiment as POSITIVE, NEUTRAL, " +
                    "or NEGATIVE. Respond in plain text only, no markdown formatting." +
                    "\n\nText:\n" + truncatedText;

            String aiResponse = groqClientService.complete(prompt);

            String resultJson = objectMapper.writeValueAsString(
                    new SummaryResult(rawText.length(), aiResponse));

            return JobExecutionResult.builder()
                    .success(true)
                    .resultData(resultJson)
                    .message("Text summarized successfully (" + rawText.length() + " characters processed)")
                    .build();

        } catch (JobExecutionException e) {
            throw e;
        } catch (Exception e) {
            throw new JobExecutionException("Failed to summarize text: " + e.getMessage(), e);
        }
    }

    private record SummaryResult(int originalTextLength, String aiSummary) {}
}