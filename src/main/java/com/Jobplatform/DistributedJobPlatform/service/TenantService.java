package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.Tenant;
import com.Jobplatform.DistributedJobPlatform.entity.TenantApiKey;
import com.Jobplatform.DistributedJobPlatform.repository.TenantApiKeyRepository;
import com.Jobplatform.DistributedJobPlatform.repository.TenantRepository;
import com.Jobplatform.DistributedJobPlatform.security.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com.Jobplatform.DistributedJobPlatform.dto.JobResultDTO;
import com.Jobplatform.DistributedJobPlatform.service.JobResultService;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class TenantService {

    private final TenantRepository tenantRepository;
    private final TenantApiKeyRepository tenantApiKeyRepository;
    private final SecureRandom secureRandom = new SecureRandom();
    private final JobResultService jobResultService;

    public TenantService(TenantRepository tenantRepository,
                         TenantApiKeyRepository tenantApiKeyRepository,
                         JobResultService jobResultService
    ) {
        this.tenantRepository = tenantRepository;
        this.tenantApiKeyRepository = tenantApiKeyRepository;
        this.jobResultService=jobResultService;
    }

    public Tenant createTenant(String tenantName, String contactEmail) {
        Tenant tenant = Tenant.builder()
                .tenantName(tenantName)
                .contactEmail(contactEmail)
                .isActive(true)
                .build();

        Tenant saved = tenantRepository.save(tenant);
        log.info("Created tenant [{}] - {}", saved.getId(), tenantName);
        return saved;
    }

    /**
     * Generates a new API key for a tenant. The key itself is a random
     * 32-byte value, base64-encoded - not derived from anything guessable.
     */
    public TenantApiKey generateApiKey(UUID tenantId, String keyLabel) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String key = "jp_" + Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        TenantApiKey apiKey = TenantApiKey.builder()
                .tenantId(tenantId)
                .apiKey(key)
                .keyLabel(keyLabel)
                .isActive(true)
                .build();

        TenantApiKey saved = tenantApiKeyRepository.save(apiKey);
        log.info("Generated API key [{}] for tenant [{}]", keyLabel, tenantId);
        return saved;
    }

    public Optional<Tenant> getTenant(UUID tenantId) {
        return tenantRepository.findById(tenantId);
    }

    public List<Tenant> getAllTenants() {
        return tenantRepository.findAll();
    }

    public List<TenantApiKey> getApiKeysForTenant(UUID tenantId) {
        return tenantApiKeyRepository.findByTenantId(tenantId);
    }

    public Tenant suspendTenant(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Tenant not found: " + tenantId));
        tenant.setIsActive(false);
        Tenant saved = tenantRepository.save(tenant);
        log.warn("Tenant [{}] suspended", tenantId);
        return saved;
    }

    public Tenant reactivateTenant(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Tenant not found: " + tenantId));
        tenant.setIsActive(true);
        Tenant saved = tenantRepository.save(tenant);
        log.info("Tenant [{}] reactivated", tenantId);
        return saved;
    }

    /**
     * Builds the richer TenantContext object for a given tenant ID.
     * Called by services that need more than just the bare ID -
     * e.g. RateLimitService needs rateLimitPerMinute, maxConcurrentJobs.
     */
    public TenantContext buildContext(UUID tenantId) {
        if (tenantId == null) {
            return null;
        }

        return tenantRepository.findById(tenantId)
                .map(tenant -> TenantContext.builder()
                        .tenantId(tenant.getId())
                        .tenantName(tenant.getTenantName())
                        .rateLimitPerMinute(tenant.getRateLimitPerMinute())
                        .maxConcurrentJobs(tenant.getMaxConcurrentJobs())
                        .isActive(tenant.getIsActive())
                        .build())
                .orElse(null);
    }
}