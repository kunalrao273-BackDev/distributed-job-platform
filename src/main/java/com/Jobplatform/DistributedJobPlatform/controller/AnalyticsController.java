package com.Jobplatform.DistributedJobPlatform.controller;

import com.Jobplatform.DistributedJobPlatform.dto.AnalyticsDTO;
import com.Jobplatform.DistributedJobPlatform.security.TenantContextHolder;
import com.Jobplatform.DistributedJobPlatform.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public ResponseEntity<AnalyticsDTO> getSummary(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            @RequestParam(defaultValue = "false") boolean scopedToTenant) {

        LocalDateTime effectiveStart = start != null ? start : LocalDateTime.now().minusHours(24);
        LocalDateTime effectiveEnd = end != null ? end : LocalDateTime.now();

        UUID tenantId = scopedToTenant ? TenantContextHolder.getTenantId() : null;

        var summary = analyticsService.getSummary(tenantId, effectiveStart, effectiveEnd);
        return ResponseEntity.ok(AnalyticsDTO.fromSummary(summary));
    }
}