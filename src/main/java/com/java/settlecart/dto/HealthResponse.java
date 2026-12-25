package com.java.settlecart.dto;

import java.time.Instant;

/**
 * Immutable DTO (Java 21 record) returned by GET /api/health.
 * Carries data only — no routing, validation, or database logic.
 */
public record HealthResponse(
        String status,
        String service,
        Instant timestamp
) {
}
