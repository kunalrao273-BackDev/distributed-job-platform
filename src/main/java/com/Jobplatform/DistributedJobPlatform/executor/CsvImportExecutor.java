package com.Jobplatform.DistributedJobPlatform.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencsv.CSVReader;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

@Component
public class CsvImportExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;

    public CsvImportExecutor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String getSupportedType() {
        return "CSV_DATA_IMPORT";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);
            String filePath = node.get("filePath").asText();
            int expectedColumns = node.has("expectedColumns") ? node.get("expectedColumns").asInt() : -1;

            File csvFile = new File(filePath);
            if (!csvFile.exists()) {
                throw new JobExecutionException("CSV file not found: " + filePath);
            }

            int successCount = 0;
            int skippedCount = 0;
            List<String> skipReasons = new ArrayList<>();

            try (CSVReader reader = new CSVReader(new FileReader(csvFile))) {
                String[] header = reader.readNext(); // skip header row
                if (header == null) {
                    throw new JobExecutionException("CSV file is empty: " + filePath);
                }

                int columnsToCheck = expectedColumns > 0 ? expectedColumns : header.length;

                String[] row;
                int rowNum = 1;
                while ((row = reader.readNext()) != null) {
                    rowNum++;

                    if (row.length != columnsToCheck) {
                        skippedCount++;
                        skipReasons.add("Row " + rowNum + ": expected " + columnsToCheck + " columns, got " + row.length);
                        continue;
                    }

                    boolean hasEmptyField = false;
                    for (String field : row) {
                        if (field == null || field.isBlank()) {
                            hasEmptyField = true;
                            break;
                        }
                    }

                    if (hasEmptyField) {
                        skippedCount++;
                        skipReasons.add("Row " + rowNum + ": contains empty field(s)");
                        continue;
                    }

                    successCount++;
                }
            }

            String resultJson = String.format(
                    "{\"successCount\":%d,\"skippedCount\":%d,\"totalRows\":%d,\"skipReasons\":%s}",
                    successCount, skippedCount, successCount + skippedCount,
                    objectMapper.writeValueAsString(skipReasons));

            return JobExecutionResult.builder()
                    .success(true)
                    .resultData(resultJson)
                    .message(String.format("CSV import: %d row(s) succeeded, %d row(s) skipped",
                            successCount, skippedCount))
                    .build();

        } catch (JobExecutionException e) {
            throw e;
        } catch (Exception e) {
            throw new JobExecutionException("Failed to import CSV: " + e.getMessage(), e);
        }
    }
}