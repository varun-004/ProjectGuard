package com.projectguard.security;

import com.projectguard.entity.PlatformAuditLog;
import com.projectguard.repository.PlatformAuditLogRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * Phase 19 — Lightweight API Performance & Error Monitoring Filter.
 * Captures genuine request latency and HTTP error metrics across /api/** endpoints.
 * Never logs request bodies, passwords, or Authorization headers.
 */
@Component
public class ApiMonitoringFilter extends OncePerRequestFilter {

    private final PlatformAuditLogRepository auditLogRepository;

    private final LongAdder totalRequests = new LongAdder();
    private final LongAdder totalErrors = new LongAdder();
    private final LongAdder totalDurationMs = new LongAdder();
    private final ConcurrentHashMap<String, EndpointMetrics> endpointStats = new ConcurrentHashMap<>();

    public ApiMonitoringFilter(PlatformAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        if (path == null || !path.startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        long startNs = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = Math.max(0L, (System.nanoTime() - startNs) / 1_000_000L);
            int status = response.getStatus();
            boolean isError = status >= 400;

            totalRequests.increment();
            totalDurationMs.add(durationMs);
            if (isError) {
                totalErrors.increment();
            }

            String normalizedKey = request.getMethod() + " " + normalizeEndpoint(path);
            endpointStats.computeIfAbsent(normalizedKey, k -> new EndpointMetrics()).record(durationMs, isError);

            // Persist security denials (401/403) and server errors (5xx) into platform_audit_logs
            if (status == 401 || status == 403 || status >= 500) {
                try {
                    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                    String actor = (auth != null && auth.isAuthenticated()) ? auth.getName() : "anonymous";
                    String role = (auth != null && !auth.getAuthorities().isEmpty())
                            ? auth.getAuthorities().iterator().next().getAuthority() : "NONE";

                    PlatformAuditLog logEntry = new PlatformAuditLog();
                    logEntry.setActorUsername(actor);
                    logEntry.setActorRole(role);
                    logEntry.setAction(status >= 500 ? "API_SERVER_ERROR" : "API_ACCESS_DENIED");
                    logEntry.setHttpMethod(request.getMethod());
                    logEntry.setEndpointPath(path.length() > 250 ? path.substring(0, 250) : path);
                    logEntry.setStatusCode(status);
                    logEntry.setDurationMs(durationMs);
                    logEntry.setOutcome(status >= 500 ? "ERROR" : "DENIED");
                    logEntry.setDetails("HTTP " + status + " recorded by API monitoring filter.");
                    auditLogRepository.save(logEntry);
                } catch (Exception ignored) {
                    // Never break main request flow due to monitoring write
                }
            }
        }
    }

    public Map<String, Object> getPerformanceSnapshot() {
        long reqs = totalRequests.sum();
        long errs = totalErrors.sum();
        long dur = totalDurationMs.sum();

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("totalApiRequests", reqs);
        snapshot.put("totalErrorResponses", errs);
        snapshot.put("errorRatePercentage", reqs > 0 ? Math.round(((double) errs / reqs) * 10000.0) / 100.0 : 0.0);
        snapshot.put("averageLatencyMs", reqs > 0 ? Math.round(((double) dur / reqs) * 100.0) / 100.0 : 0.0);

        List<Map<String, Object>> topEndpoints = endpointStats.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue().count.sum(), a.getValue().count.sum()))
                .limit(12)
                .map(e -> {
                    EndpointMetrics m = e.getValue();
                    long c = m.count.sum();
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("endpoint", e.getKey());
                    row.put("requests", c);
                    row.put("errors", m.errors.sum());
                    row.put("avgLatencyMs", c > 0 ? Math.round(((double) m.durationMs.sum() / c) * 100.0) / 100.0 : 0.0);
                    row.put("maxLatencyMs", m.maxDurationMs.get());
                    return row;
                })
                .toList();
        snapshot.put("endpointBreakdown", topEndpoints);
        return snapshot;
    }

    private String normalizeEndpoint(String path) {
        return path.replaceAll("/\\d+", "/{id}");
    }

    private static class EndpointMetrics {
        final LongAdder count = new LongAdder();
        final LongAdder errors = new LongAdder();
        final LongAdder durationMs = new LongAdder();
        final AtomicLong maxDurationMs = new AtomicLong(0L);

        void record(long ms, boolean err) {
            count.increment();
            durationMs.add(ms);
            if (err) errors.increment();
            maxDurationMs.accumulateAndGet(ms, Math::max);
        }
    }
}

