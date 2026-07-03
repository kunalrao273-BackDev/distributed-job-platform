package com.Jobplatform.DistributedJobPlatform.controller;

import com.Jobplatform.DistributedJobPlatform.dto.CreateTenantRequest;
import com.Jobplatform.DistributedJobPlatform.dto.TenantDTO;
import com.Jobplatform.DistributedJobPlatform.entity.Tenant;
import com.Jobplatform.DistributedJobPlatform.entity.TenantApiKey;
import com.Jobplatform.DistributedJobPlatform.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @PostMapping
    public ResponseEntity<TenantDTO> createTenant(@Valid @RequestBody CreateTenantRequest request) {
        Tenant tenant = tenantService.createTenant(request.getTenantName(), request.getContactEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(TenantDTO.fromEntity(tenant));
    }

    @GetMapping
    public ResponseEntity<List<TenantDTO>> getAllTenants() {
        List<TenantDTO> tenants = tenantService.getAllTenants()
                .stream()
                .map(TenantDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(tenants);
    }

    @GetMapping("/{tenantId}")
    public ResponseEntity<TenantDTO> getTenant(@PathVariable UUID tenantId) {
        return tenantService.getTenant(tenantId)
                .map(t -> ResponseEntity.ok(TenantDTO.fromEntity(t)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{tenantId}/api-keys")
    public ResponseEntity<TenantApiKey> generateApiKey(@PathVariable UUID tenantId,
                                                       @RequestParam String label) {
        TenantApiKey apiKey = tenantService.generateApiKey(tenantId, label);
        return ResponseEntity.status(HttpStatus.CREATED).body(apiKey);
    }

    @GetMapping("/{tenantId}/api-keys")
    public ResponseEntity<List<TenantApiKey>> getApiKeys(@PathVariable UUID tenantId) {
        return ResponseEntity.ok(tenantService.getApiKeysForTenant(tenantId));
    }

    @PostMapping("/{tenantId}/suspend")
    public ResponseEntity<TenantDTO> suspendTenant(@PathVariable UUID tenantId) {
        Tenant tenant = tenantService.suspendTenant(tenantId);
        return ResponseEntity.ok(TenantDTO.fromEntity(tenant));
    }

    @PostMapping("/{tenantId}/reactivate")
    public ResponseEntity<TenantDTO> reactivateTenant(@PathVariable UUID tenantId) {
        Tenant tenant = tenantService.reactivateTenant(tenantId);
        return ResponseEntity.ok(TenantDTO.fromEntity(tenant));
    }
}