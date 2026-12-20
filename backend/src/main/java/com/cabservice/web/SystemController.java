package com.cabservice.web;

import java.lang.management.ManagementFactory;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** /health, /version and /api/v1/metrics contracts used by Postman and portfolio-hub. */
@RestController
public class SystemController {

    private static final long MB = 1024L * 1024L;

    private final HealthEndpoint healthEndpoint;
    private final String version;

    public SystemController(HealthEndpoint healthEndpoint, @Value("${app.version:2.0.0}") String version) {
        this.healthEndpoint = healthEndpoint;
        this.version = version;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        boolean up = Status.UP.equals(healthEndpoint.health().getStatus());
        return ResponseEntity.status(up ? 200 : 503).body(Map.of("status", up ? "ok" : "degraded"));
    }

    @GetMapping("/version")
    public Map<String, String> version() {
        return Map.of("service", "cab-service", "version", version);
    }

    @GetMapping("/api/v1/metrics")
    public Map<String, Object> metrics() {
        Runtime rt = Runtime.getRuntime();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("service", "cab-service");
        m.put("version", version);
        m.put("uptimeMs", ManagementFactory.getRuntimeMXBean().getUptime());
        m.put("heapUsedMb", (rt.totalMemory() - rt.freeMemory()) / MB);
        m.put("heapMaxMb", rt.maxMemory() / MB);
        m.put("processors", rt.availableProcessors());
        m.put("timestamp", Instant.now().toString());
        return m;
    }
}
