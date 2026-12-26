package com.java.settlecart.dto.response;

import java.time.Instant;
import java.util.Map;

/**
 * Standard JSON error contract returned for all API errors.
 * Never exposes stack traces, SQL errors, or internal class names.
 * Includes requestId so users/support can trace the exact server log entry.
 */
public record ApiErrorResponse(
                Instant timestamp,
                int status,
                String error,
                String message,
                String path,
                String requestId,
                Map<String, String> fieldErrors) {
}
