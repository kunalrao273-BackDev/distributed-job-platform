package com.Jobplatform.DistributedJobPlatform.executor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

@Component
public class JsonToExcelExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final String storagePath;

    public JsonToExcelExecutor(ObjectMapper objectMapper,
                               @Qualifier("storagePath") String storagePath) {
        this.objectMapper = objectMapper;
        this.storagePath = storagePath;
    }

    @Override
    public String getSupportedType() {
        return "JSON_TO_EXCEL_CONVERTER";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode root = objectMapper.readTree(payload);
            JsonNode dataArray = root.get("data");

            if (dataArray == null || !dataArray.isArray() || dataArray.isEmpty()) {
                throw new JobExecutionException("Payload must contain a non-empty 'data' array");
            }

            List<String> columns = extractColumns(dataArray.get(0));

            String fileName = "json_export_" + UUID.randomUUID() + ".xlsx";
            File outputFile = new File(storagePath, fileName);

            try (Workbook workbook = new XSSFWorkbook()) {
                Sheet sheet = workbook.createSheet("Data");

                Row header = sheet.createRow(0);
                for (int i = 0; i < columns.size(); i++) {
                    header.createCell(i).setCellValue(columns.get(i));
                }

                int rowNum = 1;
                for (JsonNode record : dataArray) {
                    Row row = sheet.createRow(rowNum++);
                    for (int i = 0; i < columns.size(); i++) {
                        JsonNode value = record.get(columns.get(i));
                        row.createCell(i).setCellValue(value != null ? value.asText() : "");
                    }
                }

                for (int i = 0; i < columns.size(); i++) {
                    sheet.autoSizeColumn(i);
                }

                try (FileOutputStream fos = new FileOutputStream(outputFile)) {
                    workbook.write(fos);
                }
            }

            String resultJson = String.format(
                    "{\"rowCount\":%d,\"columnCount\":%d,\"fileName\":\"%s\"}",
                    dataArray.size(), columns.size(), fileName);

            return JobExecutionResult.builder()
                    .success(true)
                    .outputFilePath(outputFile.getAbsolutePath())
                    .resultData(resultJson)
                    .message(String.format("Converted %d JSON record(s) to Excel with %d columns",
                            dataArray.size(), columns.size()))
                    .build();

        } catch (JobExecutionException e) {
            throw e;
        } catch (Exception e) {
            throw new JobExecutionException("Failed to convert JSON to Excel: " + e.getMessage(), e);
        }
    }

    private List<String> extractColumns(JsonNode firstRecord) {
        List<String> columns = new ArrayList<>();
        Iterator<String> fieldNames = firstRecord.fieldNames();
        while (fieldNames.hasNext()) {
            columns.add(fieldNames.next());
        }
        return columns;
    }
}