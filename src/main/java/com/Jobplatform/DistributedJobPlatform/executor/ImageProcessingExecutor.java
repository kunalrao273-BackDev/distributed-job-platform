package com.Jobplatform.DistributedJobPlatform.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class ImageProcessingExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final String storagePath;

    public ImageProcessingExecutor(ObjectMapper objectMapper,
                                   @Qualifier("storagePath") String storagePath) {
        this.objectMapper = objectMapper;
        this.storagePath = storagePath;
    }

    @Override
    public String getSupportedType() {
        return "IMAGE_PROCESSING";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);
            String imagePath = node.get("imagePath").asText();

            List<String> operations = new ArrayList<>();
            if (node.has("operations")) {
                node.get("operations").forEach(op -> operations.add(op.asText().toUpperCase()));
            }

            File sourceFile = new File(imagePath);
            if (!sourceFile.exists()) {
                throw new JobExecutionException("Source image not found: " + imagePath);
            }

            String outputFileName = "processed_" + UUID.randomUUID() + ".jpg";
            File outputFile = new File(storagePath, outputFileName);

            Thumbnails.Builder<File> builder = Thumbnails.of(sourceFile);

            boolean resized = false;

            if (operations.contains("RESIZE")) {
                int width = node.has("width") ? node.get("width").asInt() : 800;
                int height = node.has("height") ? node.get("height").asInt() : 600;
                builder = builder.size(width, height);
                resized = true;
            }
            if (!resized) {
                builder = builder.scale(1.0); // no resize requested - keep original dimensions
            }

            if (operations.contains("COMPRESS")) {
                double quality = node.has("quality") ? node.get("quality").asDouble() : 0.7;
                builder = builder.outputQuality(quality);
            }

            if (operations.contains("GRAYSCALE")) {
                builder = builder.addFilter(img -> {
                    BufferedImage gray = new BufferedImage(
                            img.getWidth(), img.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
                    gray.getGraphics().drawImage(img, 0, 0, null);
                    return gray;
                });
            }

            builder.toFile(outputFile);

            long originalSize = sourceFile.length();
            long processedSize = outputFile.length();

            String resultJson = String.format(
                    "{\"operationsApplied\":%s,\"originalSizeBytes\":%d,\"processedSizeBytes\":%d,\"fileName\":\"%s\"}",
                    objectMapper.writeValueAsString(operations), originalSize, processedSize, outputFileName);

            return JobExecutionResult.builder()
                    .success(true)
                    .outputFilePath(outputFile.getAbsolutePath())
                    .resultData(resultJson)
                    .message("Applied operations " + operations + " to " + sourceFile.getName())
                    .build();

        } catch (JobExecutionException e) {
            throw e;
        } catch (Exception e) {
            throw new JobExecutionException("Failed to process image: " + e.getMessage(), e);
        }
    }
}