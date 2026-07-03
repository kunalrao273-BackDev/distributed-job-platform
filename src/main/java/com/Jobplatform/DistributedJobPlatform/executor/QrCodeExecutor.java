package com.Jobplatform.DistributedJobPlatform.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@Component
public class QrCodeExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final String storagePath;

    public QrCodeExecutor(ObjectMapper objectMapper,
                          @Qualifier("storagePath") String storagePath) {
        this.objectMapper = objectMapper;
        this.storagePath = storagePath;
    }

    @Override
    public String getSupportedType() {
        return "QR_CODE_GENERATOR";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);
            String content = node.get("content").asText();
            int size = node.has("size") ? node.get("size").asInt() : 300;

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size);

            String fileName = "qrcode_" + UUID.randomUUID() + ".png";
            File outputFile = new File(storagePath, fileName);

            MatrixToImageWriter.writeToPath(matrix, "PNG", outputFile.toPath());

            return JobExecutionResult.builder()
                    .success(true)
                    .outputFilePath(outputFile.getAbsolutePath())
                    .resultData(String.format("{\"content\":\"%s\",\"size\":%d,\"fileName\":\"%s\"}",
                            content, size, fileName))
                    .message("QR code generated successfully for: " + content)
                    .build();

        } catch (WriterException | IOException e) {
            throw new JobExecutionException("Failed to generate QR code: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new JobExecutionException("Invalid payload for QR code generation: " + e.getMessage(), e);
        }
    }
}