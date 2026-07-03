package com.Jobplatform.DistributedJobPlatform.executor;

import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.repository.JobRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.UUID;

@Component
public class DataExportExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final JobRepository jobRepository;
    private final String storagePath;

    public DataExportExecutor(ObjectMapper objectMapper,
                              JobRepository jobRepository,
                              @Qualifier("storagePath") String storagePath) {
        this.objectMapper = objectMapper;
        this.jobRepository = jobRepository;
        this.storagePath = storagePath;
    }

    @Override
    public String getSupportedType() {
        return "DATA_EXPORT";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);
            String entity = node.has("entity") ? node.get("entity").asText() : "JOBS";

            if (!"JOBS".equalsIgnoreCase(entity)) {
                throw new JobExecutionException("Unsupported export entity: " + entity + " (only JOBS supported currently)");
            }

            List<Job> jobs = jobRepository.findAll();

            String fileName = "export_jobs_" + UUID.randomUUID() + ".xlsx";
            File outputFile = new File(storagePath, fileName);

            try (Workbook workbook = new XSSFWorkbook()) {
                Sheet sheet = workbook.createSheet("Jobs Export");

                Row header = sheet.createRow(0);
                String[] columns = {"ID", "Type", "Status", "Priority", "Retry Count", "Created At"};
                for (int i = 0; i < columns.length; i++) {
                    header.createCell(i).setCellValue(columns[i]);
                }

                int rowNum = 1;
                for (Job job : jobs) {
                    Row row = sheet.createRow(rowNum++);
                    row.createCell(0).setCellValue(job.getId().toString());
                    row.createCell(1).setCellValue(job.getType().name());
                    row.createCell(2).setCellValue(job.getStatus().name());
                    row.createCell(3).setCellValue(job.getPriority().name());
                    row.createCell(4).setCellValue(job.getRetryCount());
                    row.createCell(5).setCellValue(job.getCreatedAt() != null ? job.getCreatedAt().toString() : "");
                }

                for (int i = 0; i < columns.length; i++) {
                    sheet.autoSizeColumn(i);
                }

                try (FileOutputStream fos = new FileOutputStream(outputFile)) {
                    workbook.write(fos);
                }
            }

            String resultJson = String.format("{\"entity\":\"%s\",\"rowCount\":%d,\"fileName\":\"%s\"}",
                    entity, jobs.size(), fileName);

            return JobExecutionResult.builder()
                    .success(true)
                    .outputFilePath(outputFile.getAbsolutePath())
                    .resultData(resultJson)
                    .message(String.format("Exported %d job(s) to %s", jobs.size(), fileName))
                    .build();

        } catch (JobExecutionException e) {
            throw e;
        } catch (Exception e) {
            throw new JobExecutionException("Failed to export data: " + e.getMessage(), e);
        }
    }
}