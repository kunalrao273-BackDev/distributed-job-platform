package com.Jobplatform.DistributedJobPlatform.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.UUID;

@Component
public class ThumbnailGeneratorExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final String storagePath;

    public ThumbnailGeneratorExecutor(ObjectMapper objectMapper,
                                      @Qualifier("storagePath") String storagePath) {
        this.objectMapper = objectMapper;
        this.storagePath = storagePath;
    }

    @Override
    public String getSupportedType() {
        return "THUMBNAIL_GENERATOR";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);
            String sourceImagePath = node.get("sourceImagePath").asText();
            int width = node.has("width") ? node.get("width").asInt() : 150;
            int height = node.has("height") ? node.get("height").asInt() : 150;

            File sourceFile = new File(sourceImagePath);
            if (!sourceFile.exists()) {
                throw new JobExecutionException("Source image not found: " + sourceImagePath);
            }

            String thumbFileName = "thumb_" + UUID.randomUUID() + ".jpg";
            File outputFile = new File(storagePath, thumbFileName);

            Thumbnails.of(sourceFile)
                    .size(width, height)
                    .toFile(outputFile);

            long originalSize = sourceFile.length();
            long thumbSize = outputFile.length();

            String resultJson = String.format(
                    "{\"originalSizeBytes\":%d,\"thumbnailSizeBytes\":%d,\"width\":%d,\"height\":%d,\"fileName\":\"%s\"}",
                    originalSize, thumbSize, width, height, thumbFileName);

            return JobExecutionResult.builder()
                    .success(true)
                    .outputFilePath(outputFile.getAbsolutePath())
                    .resultData(resultJson)
                    .message(String.format("Generated %dx%d thumbnail from %s", width, height, sourceFile.getName()))
                    .build();

        } catch (JobExecutionException e) {
            throw e;
        } catch (Exception e) {
            throw new JobExecutionException("Failed to generate thumbnail: " + e.getMessage(), e);
        }
    }
}