package com.Jobplatform.DistributedJobPlatform.controller;

import com.Jobplatform.DistributedJobPlatform.service.JobResultService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
public class FileDownloadController {

    private final JobResultService jobResultService;

    public FileDownloadController(JobResultService jobResultService) {
        this.jobResultService = jobResultService;
    }

    @GetMapping("/job/{jobId}/download")
    public ResponseEntity<?> downloadJobOutput(@PathVariable UUID jobId) {
        var result = jobResultService.getResult(jobId).orElse(null);

        if (result == null || result.getOutputFilePath() == null) {
            return ResponseEntity.notFound().build();
        }

        File file = new File(result.getOutputFilePath());
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        FileSystemResource resource = new FileSystemResource(file);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getName() + "\"")
                .body(resource);
    }
}