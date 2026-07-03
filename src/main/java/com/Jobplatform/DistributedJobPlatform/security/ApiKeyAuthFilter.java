package com.Jobplatform.DistributedJobPlatform.security;

import com.Jobplatform.DistributedJobPlatform.entity.TenantApiKey;
import com.Jobplatform.DistributedJobPlatform.repository.TenantApiKeyRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "x-api-key";

    private final TenantApiKeyRepository tenantApiKeyRepository;

    public ApiKeyAuthFilter(TenantApiKeyRepository tenantApiKeyRepository) {
        this.tenantApiKeyRepository = tenantApiKeyRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String apiKey = request.getHeader(API_KEY_HEADER);

      /*    if (apiKey != null && !apiKey.isBlank()) {
            Optional<TenantApiKey> tenantKey =
                    tenantApiKeyRepository.findByApiKeyAndIsActive(apiKey, true);

            if (tenantKey.isPresent()) {
                TenantApiKey key = tenantKey.get();
                TenantContextHolder.setTenantId(key.getTenantId());

                key.setLastUsedAt(LocalDateTime.now());
                tenantApiKeyRepository.save(key);
            }
        }   */

        System.out.println("API KEY HEADER RECEIVED: [" + apiKey + "]");


        /*
        if (apiKey != null && !apiKey.isBlank()) {
            Optional<TenantApiKey> tenantKey =
                    tenantApiKeyRepository.findByApiKeyAndIsActive(apiKey, true);

            System.out.println("TENANT KEY LOOKUP RESULT: " + tenantKey.isPresent());

            if (tenantKey.isPresent()) {
                TenantApiKey key = tenantKey.get();
                TenantContextHolder.setTenantId(key.getTenantId());

                System.out.println("TENANT CONTEXT SET TO: " + key.getTenantId());

                key.setLastUsedAt(LocalDateTime.now());
                tenantApiKeyRepository.save(key);
            }
        }


         */

        System.out.println("RATE-LIMIT-DEBUG: header=[" + apiKey + "]");

        if (apiKey != null && !apiKey.isBlank()) {
            Optional<TenantApiKey> tenantKey =
                    tenantApiKeyRepository.findByApiKeyAndIsActive(apiKey, true);

            System.out.println("RATE-LIMIT-DEBUG: key found=" + tenantKey.isPresent());

            if (tenantKey.isPresent()) {
                TenantApiKey key = tenantKey.get();
                TenantContextHolder.setTenantId(key.getTenantId());

                System.out.println("RATE-LIMIT-DEBUG: tenant set=" + key.getTenantId());

                key.setLastUsedAt(LocalDateTime.now());
                tenantApiKeyRepository.save(key);
            }
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            // always clear context after request - prevents leaking tenant
            // context into the next request handled by the same thread
            TenantContextHolder.clear();
        }
    }
}