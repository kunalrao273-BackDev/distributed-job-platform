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
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class ExcelReportGeneratorExecutor implements JobExecutor {

    private final ObjectMapper objectMapper;
    private final JobRepository jobRepository;
    private final String storagePath;

    public ExcelReportGeneratorExecutor(ObjectMapper objectMapper,
                                        JobRepository jobRepository,
                                        @Qualifier("storagePath") String storagePath) {
        this.objectMapper = objectMapper;
        this.jobRepository = jobRepository;
        this.storagePath = storagePath;
    }

    @Override
    public String getSupportedType() {
        return "EXCEL_REPORT_GENERATOR";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            List<Job> allJobs = jobRepository.findAll();

            Map<String, Long> countsByType = allJobs.stream()
                    .collect(Collectors.groupingBy(j -> j.getType().name(), Collectors.counting()));
            Map<String, Long> countsByStatus = allJobs.stream()
                    .collect(Collectors.groupingBy(j -> j.getStatus().name(), Collectors.counting()));

            String fileName = "report_" + UUID.randomUUID() + ".xlsx";
            File outputFile = new File(storagePath, fileName);

            try (Workbook workbook = new XSSFWorkbook()) {
                CellStyle headerStyle = createHeaderStyle(workbook);

                buildSummarySheet(workbook, headerStyle, allJobs.size(), countsByType, countsByStatus);
                buildJobsSheet(workbook, headerStyle, allJobs);

                try (FileOutputStream fos = new FileOutputStream(outputFile)) {
                    workbook.write(fos);
                }
            }

            String resultJson = String.format(
                    "{\"totalJobs\":%d,\"sheets\":[\"Summary\",\"All Jobs\"],\"fileName\":\"%s\"}",
                    allJobs.size(), fileName);

            return JobExecutionResult.builder()
                    .success(true)
                    .outputFilePath(outputFile.getAbsolutePath())
                    .resultData(resultJson)
                    .message("Generated Excel report with " + allJobs.size() + " job(s) across 2 sheets")
                    .build();

        } catch (Exception e) {
            throw new JobExecutionException("Failed to generate Excel report: " + e.getMessage(), e);
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private void buildSummarySheet(Workbook workbook, CellStyle headerStyle, int totalJobs,
                                   Map<String, Long> byType, Map<String, Long> byStatus) {
        Sheet sheet = workbook.createSheet("Summary");

        Row titleRow = sheet.createRow(0);
        titleRow.createCell(0).setCellValue("Job Platform Summary Report");

        Row totalRow = sheet.createRow(2);
        totalRow.createCell(0).setCellValue("Total Jobs:");
        totalRow.createCell(1).setCellValue(totalJobs);

        int rowNum = 4;
        Row byTypeHeader = sheet.createRow(rowNum++);
        writeHeaderRow(byTypeHeader, headerStyle, "Job Type", "Count");
        for (Map.Entry<String, Long> entry : byType.entrySet()) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(entry.getKey());
            row.createCell(1).setCellValue(entry.getValue());
        }

        rowNum += 1;
        Row byStatusHeader = sheet.createRow(rowNum++);
        writeHeaderRow(byStatusHeader, headerStyle, "Status", "Count");
        for (Map.Entry<String, Long> entry : byStatus.entrySet()) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(entry.getKey());
            row.createCell(1).setCellValue(entry.getValue());
        }

        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
    }

    private void buildJobsSheet(Workbook workbook, CellStyle headerStyle, List<Job> jobs) {
        Sheet sheet = workbook.createSheet("All Jobs");

        Row header = sheet.createRow(0);
        String[] columns = {"ID", "Type", "Status", "Priority", "Retry Count", "Created At"};
        for (int i = 0; i < columns.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(headerStyle);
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
    }

    private void writeHeaderRow(Row row, CellStyle style, String... values) {
        for (int i = 0; i < values.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(values[i]);
            cell.setCellStyle(style);
        }
    }
}