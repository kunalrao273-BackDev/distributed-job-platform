package com.Jobplatform.DistributedJobPlatform.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    @GetMapping("/")
    public String home() {
        return "dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "dashboard";
    }

    @GetMapping("/jobs")
    public String jobs() {
        return "jobs";
    }

    @GetMapping("/jobs/{jobId}")
    public String jobDetail() {
        return "job-detail";
    }

    @GetMapping("/workers")
    public String workers() {
        return "workers";
    }

    @GetMapping("/dlq")
    public String dlq() {
        return "dlq";
    }

    @GetMapping("/analytics")
    public String analytics() {
        return "analytics";
    }

    @GetMapping("/tenants")
    public String tenants() {
        return "tenants";
    }

    @GetMapping("/chain")
    public String chain() {
        return "chain";
    }
}