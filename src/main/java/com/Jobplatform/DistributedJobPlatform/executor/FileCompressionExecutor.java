package com.Jobplatform.DistributedJobPlatform.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Component
public class FileCompressionExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final String storagePath;

    public FileCompressionExecutor(ObjectMapper objectMapper,
                                   @Qualifier("storagePath") String storagePath) {
        this.objectMapper = objectMapper;
        this.storagePath = storagePath;
    }

    @Override
    public String getSupportedType() {
        return "FILE_COMPRESSION";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);
            String sourcePath = node.get("sourcePath").asText();

            File sourceFile = new File(sourcePath);
            if (!sourceFile.exists()) {
                throw new JobExecutionException("Source path does not exist: " + sourcePath);
            }

            long originalSize = getTotalSize(sourceFile);

            String zipFileName = "compressed_" + UUID.randomUUID() + ".zip";
            File zipFile = new File(storagePath, zipFileName);

            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
                if (sourceFile.isDirectory()) {
                    zipDirectory(sourceFile, sourceFile.getName(), zos);
                } else {
                    zipSingleFile(sourceFile, zos);
                }
            }

            long compressedSize = zipFile.length();
            double ratio = originalSize > 0 ? (1.0 - ((double) compressedSize / originalSize)) * 100 : 0.0;

            String resultJson = String.format(
                    "{\"originalSizeBytes\":%d,\"compressedSizeBytes\":%d,\"compressionRatioPercent\":%.2f,\"fileName\":\"%s\"}",
                    originalSize, compressedSize, ratio, zipFileName);

            return JobExecutionResult.builder()
                    .success(true)
                    .outputFilePath(zipFile.getAbsolutePath())
                    .resultData(resultJson)
                    .message(String.format("Compressed %s to %s (%.1f%% reduction)",
                            sourcePath, zipFileName, ratio))
                    .build();

        } catch (JobExecutionException e) {
            throw e;
        } catch (Exception e) {
            throw new JobExecutionException("Failed to compress file: " + e.getMessage(), e);
        }
    }

    private void zipSingleFile(File file, ZipOutputStream zos) throws IOException {
        zos.putNextEntry(new ZipEntry(file.getName()));
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[4096];
            int len;
            while ((len = fis.read(buffer)) > 0) {
                zos.write(buffer, 0, len);
            }
        }
        zos.closeEntry();
    }

    private void zipDirectory(File folder, String parentName, ZipOutputStream zos) throws IOException {
        File[] files = folder.listFiles();
        if (files == null) return;

        for (File file : files) {
            String entryName = parentName + "/" + file.getName();
            if (file.isDirectory()) {
                zipDirectory(file, entryName, zos);
            } else {
                zos.putNextEntry(new ZipEntry(entryName));
                try (FileInputStream fis = new FileInputStream(file)) {
                    byte[] buffer = new byte[4096];
                    int len;
                    while ((len = fis.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                    }
                }
                zos.closeEntry();
            }
        }
    }

    private long getTotalSize(File file) {
        if (file.isFile()) {
            return file.length();
        }
        long total = 0;
        File[] files = file.listFiles();
        if (files != null) {
            for (File f : files) {
                total += getTotalSize(f);
            }
        }
        return total;
    }
}