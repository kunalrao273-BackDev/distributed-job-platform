package com.Jobplatform.DistributedJobPlatform.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class WebScraperExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private static final int TIMEOUT_MS = 10000;
    private static final int MAX_LINKS = 20;
    private static final int MAX_HEADINGS = 20;

    public WebScraperExecutor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String getSupportedType() {
        return "WEB_SCRAPER";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);
            String url = node.get("url").asText();

            Document doc = Jsoup.connect(url)
                    .timeout(TIMEOUT_MS)
                    .userAgent("Mozilla/5.0 (DistributedJobPlatform Bot)")
                    .get();

            String title = doc.title();

            Elements headingElements = doc.select("h1, h2, h3");
            List<String> headings = new ArrayList<>();
            for (Element heading : headingElements) {
                if (headings.size() >= MAX_HEADINGS) break;
                String text = heading.text().trim();
                if (!text.isEmpty()) {
                    headings.add(text);
                }
            }

            Elements linkElements = doc.select("a[href]");
            List<String> links = new ArrayList<>();
            for (Element link : linkElements) {
                if (links.size() >= MAX_LINKS) break;
                String href = link.absUrl("href");
                if (!href.isBlank() && !links.contains(href)) {
                    links.add(href);
                }
            }

            String resultJson = String.format(
                    "{\"url\":\"%s\",\"title\":\"%s\",\"headingCount\":%d,\"headings\":%s,\"linkCount\":%d,\"links\":%s}",
                    url, escapeJson(title), headings.size(), objectMapper.writeValueAsString(headings),
                    links.size(), objectMapper.writeValueAsString(links));

            return JobExecutionResult.builder()
                    .success(true)
                    .resultData(resultJson)
                    .message("Scraped " + url + " - found " + headings.size() + " heading(s), " + links.size() + " link(s)")
                    .build();

        } catch (Exception e) {
            throw new JobExecutionException("Failed to scrape URL: " + e.getMessage(), e);
        }
    }

    private String escapeJson(String text) {
        return text.replace("\"", "\\\"").replace("\n", " ");
    }
}